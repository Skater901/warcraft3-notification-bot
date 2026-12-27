package au.com.skater901.wc3.core.service

import au.com.skater901.wc3.api.core.domain.Game
import au.com.skater901.wc3.api.core.domain.exceptions.InvalidNotificationException
import au.com.skater901.wc3.api.core.service.GameNotifier
import au.com.skater901.wc3.core.dao.NotificationDAO
import au.com.skater901.wc3.utilities.collections.forEachAsync
import au.com.skater901.wc3.utilities.collections.mapAsync
import au.com.skater901.wc3.utilities.coroutines.ensureActive
import au.com.skater901.wc3.utilities.metricsWork
import jakarta.inject.Inject
import jakarta.inject.Singleton
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory

@Singleton
internal class GameNotificationService @Inject constructor(
    private val notificationDAO: NotificationDAO,
    private val gameNotifiers: Map<String, @JvmSuppressWildcards GameNotifier>,
) {
    companion object {
        private val logger = LoggerFactory.getLogger(GameNotificationService::class.java)
    }

    private val hostedGames = mutableMapOf<Long, Pair<Game, List<GameNotifier>>>()

    private val notifyGamesWork = metricsWork(::notifyGames)
    suspend fun notifyGames(currentlyHostedGames: List<Game>) {
        notifyGamesWork {
            val newGames = currentlyHostedGames.filter { it.id !in hostedGames.keys }

            val gameIds = currentlyHostedGames.map { it.id }.toSet()

            val expiredGames = hostedGames.filter { [gameId, _] -> gameId !in gameIds }

            expiredGames.keys.forEach { hostedGames.remove(it) }

            coroutineScope {
                launch {
                    // Update the game info for hosted games
                    currentlyHostedGames.filter { it.id in hostedGames.keys }
                        .forEach { hostedGames[it.id] = it to hostedGames[it.id]!!.second }

                    updateExistingGames()
                }

                launch { closeExpiredGames(expiredGames.values.toList()) }

                postNewGames(newGames)
            }
                .forEach { hostedGames[it.first.id] = it }
        }
    }

    private val postNewGamesWork = metricsWork(::postNewGames)
    private suspend fun postNewGames(newGames: List<Game>): List<Pair<Game, List<GameNotifier>>> = postNewGamesWork {
        val channelNotifications = notificationDAO.find()

        newGames.mapAsync { game ->
            game to channelNotifications.filter { it.mapNameRegexPattern.containsMatchIn(game.map) }
                .mapAsync inner@{
                    val gameNotifier = gameNotifiers[it.type] ?: return@inner null
                    try {
                        gameNotifier.apply {
                            notifyNewGame(it.id, game)
                        }
                    } catch (e: InvalidNotificationException) {
                        logger.warn("Deleting invalid notification [ {}-{} ]: {}", it.id, it.type, e.message)
                        notificationDAO.delete(it.id)
                        null
                    } catch (t: Throwable) {
                        ensureActive(t)

                        LoggerFactory.getLogger(gameNotifier.javaClass)
                            .error(
                                "Exception when notifying new game for id [ {} ] in module [ {} ]. Game: {}",
                                it.id,
                                it.type,
                                game,
                                t
                            )
                        null
                    }
                }
                .filterNotNull()
        }
    }

    private val updateExistingGamesWork = metricsWork(::updateExistingGames)
    private suspend fun updateExistingGames() {
        updateExistingGamesWork {
            hostedGames.values
                .forEachAsync { [game, notifiers] ->
                    notifiers.forEachAsync {
                        try {
                            it.updateExistingGame(game)
                        } catch (t: Throwable) {
                            ensureActive(t)

                            LoggerFactory.getLogger(it.javaClass)
                                .error("Exception when updating existing game [ {} ]", game, t)
                        }
                    }
                }
        }
    }

    private val closeExpiredGamesWork = metricsWork(::closeExpiredGames)
    private suspend fun closeExpiredGames(expiredGames: List<Pair<Game, List<GameNotifier>>>) {
        closeExpiredGamesWork {
            expiredGames.forEachAsync { [game, gameNotifiers] ->
                gameNotifiers.forEachAsync {
                    try {
                        it.closeExpiredGame(game)
                    } catch (t: Throwable) {
                        ensureActive(t)

                        LoggerFactory.getLogger(it.javaClass)
                            .error("Exception when closing existing game [ {} ]", game, t)
                    }
                }
            }
        }
    }
}