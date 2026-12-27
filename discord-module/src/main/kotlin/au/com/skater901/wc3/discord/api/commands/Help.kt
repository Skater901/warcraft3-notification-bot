package au.com.skater901.wc3.discord.api.commands

import dev.minn.jda.ktx.messages.MessageCreate
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent

internal class Help : Command {
    override val name: String = "help"
    override val description: String = "Get help on how to use this bot."

    override suspend fun handleCommand(command: SlashCommandInteractionEvent) {
        command.replySuspended(
            MessageCreate {
                embed {
                    color = 0x00FFFF

                    title = "Help"

                    field {
                        name = "Basic Usage"
                        value =
                            "Use /notify to set up a notification in the current channel. Use /stopnotify to cancel notifications for the current channel. Please note, these commands are only available to server admins."
                        inline = false
                    }

                    field {
                        name = "What Is Regex?"
                        value =
                            "Regex stands for Regular Expression, and it's a special language for matching words or phrases. For a basic pattern to match the start of a map name, use `^map_name`. For example: `^DotA`. Please note: regex is case sensitive, so you must match the case of the map name. For more complicated expressions, use https://regex101.com/."
                        inline = false
                    }

                    field {
                        name = "It's not working!"
                        value =
                            "Make sure the bot's role and the channel the bot is posting in have the Send Messages and Embed Links permissions enabled. If the bot stops working, first check if it's online. It should be online, or you won't be able to see this message. Second, use the `/healthcheck` command to see which parts are not working. If the game providers (wc3stats, wc3maps, wc3connect) are not working, there's nothing I can do, you just have to wait for the sites to start working again. For any other problem, please either [join the Discord server](https://discord.gg/vXQwUzx8va), or raise an issue [here](https://github.com/Skater901/warcraft3-notification-bot/issues)."
                        inline = false
                    }
                }
            }
        )
    }
}