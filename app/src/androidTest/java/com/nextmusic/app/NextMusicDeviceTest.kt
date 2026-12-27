package com.nextmusic.app

import android.Manifest
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.nextmusic.app.data.MusicRepository
import com.nextmusic.app.data.playback.PlaybackConnection
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.rules.RuleChain

/** Runs on an emulator through .github/workflows/device-tests.yml. */
@RunWith(AndroidJUnit4::class)
class NextMusicDeviceTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain
        .outerRule(GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS))
        .around(composeRule)

    private fun app(): NextMusicApp = composeRule.activity.application as NextMusicApp
    private fun repository(): MusicRepository = app().container.repository
    private fun playback(): PlaybackConnection = app().container.playback

    @Test
    fun libraryCreatesAndPersistsPlaylist() {
        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.onNodeWithText("Любимые треки").assertExists()

        val name = "CI Playlist ${System.currentTimeMillis()}"
        composeRule.onNodeWithTag("create_playlist").performClick()
        composeRule.onNodeWithText("Название").performTextInput(name)
        composeRule.onNodeWithText("Сохранить").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            runBlocking {
                repository().observeUserPlaylists().first().any { it.name == name }
            }
        }
        val playlist = runBlocking {
            repository().observeUserPlaylists().first().single { it.name == name }
        }
        assertTrue(playlist.trackIds.isEmpty())

        composeRule.onNodeWithText("Мои плейлисты").performScrollTo()
        composeRule.onNodeWithText(name).assertExists()
    }

    @Test
    fun expandedOpenverseCatalogIsPersisted() {
        val addedTrackId = "openverse_2d2669fa-2a8f-46e2-813d-033f27916f0c"
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runBlocking {
                repository().observeOpenverseTracks().first().any { it.id == addedTrackId }
            }
        }
        val tracks = runBlocking { repository().observeOpenverseTracks().first() }
        assertTrue(tracks.size >= 20)
        assertTrue(tracks.any { it.id == addedTrackId && it.durationMs == 46_000L })
    }

    @Test
    fun demoTrackPlaysAndContinuesInBackground() {
        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.onNodeWithText("Демо-audio · тестовые сигналы").performScrollTo()
        composeRule.onNodeWithTag("track_t01").performClick()
        composeRule.onNodeWithTag("player_play_pause").assertExists()

        composeRule.waitUntil(timeoutMillis = 15_000) {
            playback().player.value?.currentMediaItem?.mediaId == "t01"
        }
        val player = playback().player.value
        assertNotNull(player)
        assertEquals("Neon Horizon", player?.currentMediaItem?.mediaMetadata?.title)
        composeRule.waitUntil(timeoutMillis = 10_000) { playback().isPlaying.value }

        composeRule.runOnUiThread {
            player?.repeatMode = Player.REPEAT_MODE_ONE
        }
        composeRule.onNodeWithTag("player_play_pause").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { !playback().isPlaying.value }
        composeRule.onNodeWithTag("player_play_pause").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { playback().isPlaying.value }

        composeRule.runOnUiThread { composeRule.activity.moveTaskToBack(true) }
        composeRule.waitUntil(timeoutMillis = 5_000) { playback().isPlaying.value }
        assertTrue(playback().player.value?.isPlaying == true)
    }
}
