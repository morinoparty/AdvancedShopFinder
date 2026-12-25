package dev.nikomaru.advancedshopfinder.commands

import com.ghostchu.quickshop.api.QuickShopAPI
import com.ghostchu.quickshop.api.shop.Shop
import com.github.shynixn.mccoroutine.bukkit.launch
import dev.nikomaru.advancedshopfinder.AdvancedShopFinder
import dev.nikomaru.advancedshopfinder.commands.utils.ProfileSuggestions
import dev.nikomaru.advancedshopfinder.commands.utils.resolveFindOption
import dev.nikomaru.advancedshopfinder.files.server.ConfigData
import dev.nikomaru.advancedshopfinder.files.server.PlaceData
import dev.nikomaru.advancedshopfinder.utils.coroutines.async
import dev.nikomaru.advancedshopfinder.utils.coroutines.minecraft
import dev.nikomaru.advancedshopfinder.utils.data.FindOption
import dev.nikomaru.advancedshopfinder.utils.data.SortType
import dev.nikomaru.advancedshopfinder.utils.display.LuminescenceDisplay
import dev.nikomaru.advancedshopfinder.utils.shop.ShopStock
import dev.nikomaru.advancedshopfinder.utils.shop.limitedTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import org.incendo.cloud.annotations.Argument
import org.incendo.cloud.annotations.Command
import org.incendo.cloud.annotations.CommandDescription
import org.incendo.cloud.annotations.Flag
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.component.inject
import kotlin.math.hypot


@Command("advancedshopfinder|asf|shopfinder|sf")
object ShopSearchCommand : KoinComponent {
    private val quickShop: QuickShopAPI by inject()
    private val plugin: AdvancedShopFinder by inject()

    @Command("search <item>")
    @CommandDescription("アイテムを検索します")
    suspend fun searchItem(
        sender: CommandSender,
        @Argument("item") itemArray: Array<Material>,
        @Flag(value = "profile", aliases = ["p"], suggestions = ProfileSuggestions.PROFILES) profile: String?,
    ) {
        val options = resolveFindOption(sender, profile) ?: return
        val shop = quickShop.shopManager.allShops.filter {
            itemArray.toList().contains(it.item.type)
        }

        if (shop.isEmpty()) {
            sender.sendRichMessage("検索結果: 0件")
            return
        }
        var message: Component = Component.text("")
        var sum = 0

        val (newSellMessage, newSellSum) = processShops(shop, sender, message, sum, options, buying = false)
        message = newSellMessage
        sum = newSellSum


        val (newBuyMessage, newBuySum) = processShops(shop, sender, message, sum, options, buying = true)
        message = newBuyMessage
        sum = newBuySum

        sender.sendRichMessage("<color:green><lang:${itemArray.first().translationKey()}> の検索結果: ${sum}件")
        sender.sendMessage(message)
    }

    suspend fun processShops(shop: List<Shop<*, *>>, sender: CommandSender, message: Component, sum: Int, options: FindOption, buying: Boolean): Pair<Component, Int> {
        val limit = if (buying) options.limitAmountOption.buyFindLimit else options.limitAmountOption.sellFindLimit
        // 件数上限が 0 の種類は 1 件も表示しないので、チャンクの読み込みや在庫の計算もしない
        if (limit == 0) return Pair(message, sum)
        // 在庫・空き容量はショップごとに 1 回だけ求め、絞り込みと表示の両方で使う
        val stocks = ShopStock.resolve(plugin, shop.filter { it.isBuying == buying }, buying)
        var filteredShops =
            stocks
                .filter { (_, stock) -> stock.isVisible(options.showNoStockShop, options.showOwnerNotHasEnoughMoneyShop) }
                .keys
                .toList()
        val sortTypes = if (buying) options.sortOption.buySortTypes else options.sortOption.sellSortTypes
        filteredShops = if (sender !is Player) {
            if (buying) filteredShops.sortedBy { it.price } else filteredShops.sortedByDescending { it.price }
        } else {
            // 優先順位リストを連結した多段コンパレータで並び替える（先頭が第一基準）
            val comparator =
                sortTypes
                    .map { sortComparator(it, sender.location) }
                    .reduceOrNull { acc, next -> acc.then(next) }
            if (comparator != null) filteredShops.sortedWith(comparator) else filteredShops
        }
        // 並び替えた後に、プロファイルの件数上限で先頭から切り出す
        filteredShops = filteredShops.limitedTo(limit)
        var newMessage = message
        var newSum = sum

        filteredShops.forEach { shopChest ->
            newMessage = newMessage.append(sendShopInfo(sender, shopChest, stocks.getValue(shopChest)))
            newMessage = newMessage.append(Component.text("\n"))
            newSum++
        }

        if (sender is Player && filteredShops.isNotEmpty()) {

            val lightningTimeMills: Long = 1000
            val lightningIntervalMills: Long = 400
            val lightningCount: Int = 10
            val lightningDistance: Int = 200
            plugin.launch {
                // ショップのブロックを読むので、表示する位置はメインスレッドで決める
                val luminescenceDisplay = LuminescenceDisplay()
                luminescenceDisplay.addTarget(sender)
                // 別のワールドのショップは光らせない（同じ座標で今いるワールドに表示されてしまう）
                filteredShops
                    .filter { shop -> getPlayerDistance(sender.location, shop)?.let { it < lightningDistance } == true }
                    .forEach { luminescenceDisplay.addShop(it.bukkitLocation()) }
                async(Dispatchers.async) {
                    repeat(lightningCount) {
                        luminescenceDisplay.display()
                        delay(lightningTimeMills)
                        luminescenceDisplay.stop()
                        delay(lightningIntervalMills)
                    }
                }
            }
        }

        return Pair(newMessage, newSum)
    }

    private fun sendShopInfo(sender: CommandSender, shopChest: Shop<*, *>, stock: ShopStock): Component {
        val nearPlace = getNearPlace(shopChest)
        val nearTownDistance = nearPlace?.let { getPlaceDistance(it, shopChest) }
        val playerLocation = if (sender is Player) sender.location else Location(Bukkit.getWorld("world"), 0.0, 0.0, 0.0)
        val distance = getPlayerDistance(playerLocation, shopChest)
        val count = formatStock(stock, shopChest.shopStackingAmount)
        val tags = getTags(shopChest, count, distance, nearPlace, nearTownDistance)
        val item = shopChest.item
        val mm = MiniMessage.miniMessage()
        val config: ConfigData = get()
        // ショップと同じワールドに拠点が無い場合は最寄りの拠点を表示しないフォーマットを使う
        val format = if (nearPlace != null) config.format else config.formatWithoutNearTown
        val message = mm.deserialize(format, *tags).hoverEvent(item.asHoverEvent())
        if (sender !is Player) return message
        // クリックするとショップまで案内する（/sf trace は補完に出さない隠しコマンド）
        val traceButton =
            mm
                .deserialize("<aqua>[ここまで行く]")
                .clickEvent(ClickEvent.runCommand("/sf trace ${shopChest.shopId}"))
                .hoverEvent(HoverEvent.showText(mm.deserialize("<gray>クリックするとこのショップまで案内します")))
        return Component.text().append(message, Component.text(" "), traceButton).build()
    }


    /** 単一の [SortType] を [Shop] のコンパレータに変換する。多段ソートで連結して使う。 */
    private fun sortComparator(
        sortType: SortType,
        playerLocation: Location,
    ): Comparator<Shop<*, *>> =
        when (sortType) {
            SortType.ASC_PRICE_PER_STACK -> compareBy { it.price }
            SortType.DESC_PRICE_PER_STACK -> compareByDescending { it.price }
            SortType.ASC_PRICE_PER_ITEM -> compareBy { it.price / it.shopStackingAmount }
            SortType.DESC_PRICE_PER_ITEM -> compareByDescending { it.price / it.shopStackingAmount }
            // 別のワールドのショップ（距離が算出できない）は昇順・降順とも末尾に置く
            SortType.ASC_DISTANCE -> compareBy(nullsLast()) { getPlayerDistance(playerLocation, it) }
            SortType.DESC_DISTANCE -> compareBy(nullsLast(reverseOrder())) { getPlayerDistance(playerLocation, it) }
            // 同じワールドに拠点が無いショップ（最寄りが算出できない）は昇順・降順とも末尾に置く
            SortType.ASC_DISTANCE_NEAREST -> compareBy(nullsLast()) { getNearestPlaceDistance(it) }
            SortType.DESC_DISTANCE_NEAREST -> compareBy(nullsLast(reverseOrder())) { getNearestPlaceDistance(it) }
        }

    private fun getNearestPlaceDistance(shopChest: Shop<*, *>): Double? = getNearPlace(shopChest)?.let { getPlaceDistance(it, shopChest) }

    private fun getTags(shopChest: Shop<*, *>, count: String, distance: Int?, nearPlace: PlaceData?, nearTownDistance: Double?): Array<TagResolver.Single> {
        val mm = MiniMessage.miniMessage()

        val tags = mutableListOf(Placeholder.component("player-name", if (shopChest.isUnlimited) {
            Component.text("アドミンショップ")
        } else {
            Component.text(Bukkit.getOfflinePlayer(shopChest.owner.uniqueId!!).name.toString())
        }), Placeholder.component("price", Component.text(shopChest.price.toString())), Placeholder.component("shop-stacking-amount", Component.text(shopChest.shopStackingAmount.toString())), Placeholder.component("count", Component.text(count)), Placeholder.component("world", Component.text(shopChest.bukkitLocation().world.name)), Placeholder.component("x", Component.text(shopChest.bukkitLocation().blockX.toString())), Placeholder.component("y", Component.text(shopChest.bukkitLocation().blockY.toString())), Placeholder.component("z", Component.text(shopChest.bukkitLocation().blockZ.toString())), Placeholder.component("distance", Component.text(distance?.toString() ?: "-")), Placeholder.component("shop-type", mm.deserialize(if (shopChest.isBuying) "<color:red>買取" else "<color:green>販売")))

        // 最寄りの拠点はショップと同じワールドに拠点がある場合のみ差し込む
        if (nearPlace != null && nearTownDistance != null) {
            tags += Placeholder.component("near-town", mm.deserialize(nearPlace.placeName))
            tags += Placeholder.component("near-town-distance", Component.text(nearTownDistance.toInt().toString()))
        }
        return tags.toTypedArray()
    }

    /** 在庫・空き容量の表示。 */
    private fun formatStock(stock: ShopStock, stackingAmount: Int): String =
        when (stock) {
            ShopStock.Unlimited -> "無制限"
            ShopStock.Unknown -> "不明"
            is ShopStock.Counted ->
                if (stock.limitedByMoney) {
                    "${stock.amount} * ${stackingAmount}個 (オーナーの所持金まで)"
                } else {
                    "${stock.amount} * ${stackingAmount}個"
                }
        }

    /** プレイヤーからショップまでの水平距離。ショップが別のワールド（ディメンション）にある場合は null。 */
    private fun getPlayerDistance(playerLocation: Location, shopChest: Shop<*, *>): Int? {
        if (playerLocation.world != shopChest.bukkitLocation().world) return null
        return hypot(playerLocation.x - shopChest.bukkitLocation().x, playerLocation.z - shopChest.bukkitLocation().z).toInt()
    }

    /** ショップと同じワールドにある拠点のうち、最も近いものを返す。該当する拠点が無ければ null。 */
    private fun getNearPlace(shopChest: Shop<*, *>): PlaceData? = get<ConfigData>().placeData.filter {
        it.world == shopChest.bukkitLocation().world.name
    }.minByOrNull { getPlaceDistance(it, shopChest) }

    private fun getPlaceDistance(place: PlaceData, shopChest: Shop<*, *>) =
        hypot(place.x.toDouble() - shopChest.bukkitLocation().blockX, place.z.toDouble() - shopChest.bukkitLocation().blockZ)
}
