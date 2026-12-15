import com.mojang.brigadier.LiteralMessage
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType
import io.papermc.paper.command.brigadier.CommandSourceStack
import net.kyori.adventure.text.ComponentLike
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.command.CommandSender
import org.bukkit.entity.Entity
import org.bukkit.entity.Player
import org.incendo.cloud.SenderMapper

@Suppress("UnstableApiUsage")
class CommandSenderMapper : SenderMapper<CommandSourceStack, CommandSender> {
    override fun map(source: CommandSourceStack): CommandSender = source.sender

    override fun reverse(sender: CommandSender): CommandSourceStack {
        return object : CommandSourceStack {
            override fun getLocation(): Location {
                if (sender is Entity) {
                    return sender.location
                }
                val worlds = Bukkit.getWorlds()
                return Location(if (worlds.isEmpty()) null else worlds.first(), 0.0, 0.0, 0.0)
            }

            override fun getSender(): CommandSender = sender

            override fun getExecutor(): Entity? = if (sender is Entity) sender else null

            override fun getPlayerOrThrow(): Player = sender as? Player ?: throw PLAYER_REQUIRED.create()

            override fun getEntityOrThrow(): Entity = sender as? Entity ?: throw ENTITY_REQUIRED.create()

            override fun withLocation(p0: Location): CommandSourceStack = sender as CommandSourceStack

            override fun withExecutor(p0: Entity): CommandSourceStack = sender as CommandSourceStack

            // Paper 26.4 で CommandSourceStack に追加された返信用のメソッド。送信者へそのまま送る
            override fun sendReply(p0: ComponentLike) = sender.sendMessage(p0)

            override fun sendSuccess(
                p0: ComponentLike,
                p1: Boolean,
            ) = sender.sendMessage(p0)

            override fun sendFailure(p0: ComponentLike) = sender.sendMessage(p0)
        }
    }

    private companion object {
        val PLAYER_REQUIRED = SimpleCommandExceptionType(LiteralMessage("A player is required to run this command here"))
        val ENTITY_REQUIRED = SimpleCommandExceptionType(LiteralMessage("An entity is required to run this command here"))
    }
}
