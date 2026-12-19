package com.faysoft.tvambience

import com.faysoft.tvambience.data.repository.RadioBrowserRepository
import com.faysoft.tvambience.player.ExternalAudioDetectionLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioAndExternalAudioTest {

    @Test
    fun parseStationsJson_filtersInsecurePlaylistsBlankAndDuplicates() {
        val raw = """
            [
              {
                "stationuuid": "id-1",
                "name": "  Disco   Fever  ",
                "url_resolved": "https://stream.example.com/disco.mp3",
                "codec": "mp3",
                "bitrate": 128,
                "countrycode": "us",
                "tags": "disco,80s"
              },
              {
                "stationuuid": "id-http",
                "name": "Insecure HTTP",
                "url_resolved": "http://stream.example.com/http.mp3",
                "codec": "MP3",
                "bitrate": 128,
                "countrycode": "TR"
              },
              {
                "stationuuid": "id-hls",
                "name": "HLS Stream",
                "url_resolved": "https://stream.example.com/live.m3u8?token=1",
                "codec": "AAC",
                "bitrate": 96
              },
              {
                "stationuuid": "id-pls",
                "name": "Playlist Wrapper",
                "url_resolved": "https://stream.example.com/listen.pls",
                "codec": "MP3",
                "bitrate": 128
              },
              {
                "stationuuid": "id-m3u",
                "name": "M3U Wrapper",
                "url_resolved": "https://stream.example.com/listen.m3u",
                "codec": "MP3",
                "bitrate": 128
              },
              {
                "stationuuid": "id-blank",
                "name": "   ",
                "url_resolved": "https://stream.example.com/blank.mp3",
                "codec": "MP3"
              },
              {
                "stationuuid": "id-bad-codec",
                "name": "Unknown Codec",
                "url_resolved": "https://stream.example.com/stream",
                "codec": "HLS"
              },
              {
                "stationuuid": "id-1",
                "name": "Duplicate UUID",
                "url_resolved": "https://stream.example.com/other.mp3",
                "codec": "MP3"
              },
              {
                "stationuuid": "id-2",
                "name": "Duplicate URL",
                "url_resolved": "https://stream.example.com/disco.mp3",
                "codec": "MP3"
              },
              {
                "stationuuid": "id-3",
                "name": "Night Jazz AAC",
                "url_resolved": "https://stream.example.com/jazz.aac",
                "codec": "aac+",
                "bitrate": 192,
                "countrycode": "de",
                "tags": "jazz,chill"
              },
              {
                "stationuuid": "id-4",
                "name": "Opus Ambient",
                "url_resolved": "https://stream.example.com/ambient.opus",
                "codec": "opus",
                "bitrate": 64,
                "countrycode": "gb"
              }
            ]
        """.trimIndent()

        val parsed = RadioBrowserRepository.parseStationsJson(raw, limit = 2)
        assertEquals(2, parsed.size)
        assertEquals("id-1", parsed[0].id)
        assertEquals("Disco Fever", parsed[0].name)
        assertEquals("MP3", parsed[0].codec)
        assertEquals(128, parsed[0].bitrate)
        assertEquals("US", parsed[0].countryCode)
        assertEquals("US • MP3 • 128k", parsed[0].badgeText)

        assertEquals("id-3", parsed[1].id)
        assertEquals("Night Jazz AAC", parsed[1].name)
        assertEquals("AAC+", parsed[1].codec)
        assertEquals(192, parsed[1].bitrate)
        assertEquals("DE", parsed[1].countryCode)

        val allParsed = RadioBrowserRepository.parseStationsJson(raw, limit = 10)
        assertEquals(3, allParsed.size)
        assertEquals("id-4", allParsed[2].id)
    }

    @Test
    fun suggestedGenreForCategory_mapsThemesAppropriately() {
        assertEquals("disco", RadioBrowserRepository.suggestedGenreForCategory("dance_party"))
        assertEquals("jazz", RadioBrowserRepository.suggestedGenreForCategory("wine_lounge"))
        assertEquals("lofi", RadioBrowserRepository.suggestedGenreForCategory("warm_fire"))
        assertEquals("ambient", RadioBrowserRepository.suggestedGenreForCategory("space"))
        assertEquals("chillout", RadioBrowserRepository.suggestedGenreForCategory("sea_summer"))
        assertEquals("piano", RadioBrowserRepository.suggestedGenreForCategory("romantic"))
        assertEquals("classical", RadioBrowserRepository.suggestedGenreForCategory("mountains"))
        assertEquals("lofi", RadioBrowserRepository.suggestedGenreForCategory("unknown_theme"))
    }

    @Test
    fun externalAudioDetection_avoidsSelfTriggerAndCatchesExternalMusic() {
        assertTrue(ExternalAudioDetectionLogic.shouldAutoMuteOnResume(true))
        assertFalse(ExternalAudioDetectionLogic.shouldAutoMuteOnResume(false))

        // Own music not playing: 0 -> no mute, 1+ -> external music detected!
        assertFalse(
            ExternalAudioDetectionLogic.shouldAutoMuteFromPlaybackConfigs(
                externalMusicCandidateConfigs = 0,
                ownMusicPlaying = false,
                withinOwnTransitionGraceWindow = false
            )
        )
        assertTrue(
            ExternalAudioDetectionLogic.shouldAutoMuteFromPlaybackConfigs(
                externalMusicCandidateConfigs = 1,
                ownMusicPlaying = false,
                withinOwnTransitionGraceWindow = false
            )
        )

        // Own music playing: 1 -> our own player (no false positive!), 2+ -> external music started!
        assertFalse(
            ExternalAudioDetectionLogic.shouldAutoMuteFromPlaybackConfigs(
                externalMusicCandidateConfigs = 1,
                ownMusicPlaying = true,
                withinOwnTransitionGraceWindow = false
            )
        )
        assertTrue(
            ExternalAudioDetectionLogic.shouldAutoMuteFromPlaybackConfigs(
                externalMusicCandidateConfigs = 2,
                ownMusicPlaying = true,
                withinOwnTransitionGraceWindow = false
            )
        )

        // During own transition grace window: never self-trigger
        assertFalse(
            ExternalAudioDetectionLogic.shouldAutoMuteFromPlaybackConfigs(
                externalMusicCandidateConfigs = 3,
                ownMusicPlaying = false,
                withinOwnTransitionGraceWindow = true
            )
        )

        // Inactive/stalled AudioTrack with system music inactive: never false-positive mute
        assertFalse(
            ExternalAudioDetectionLogic.shouldAutoMuteFromPlaybackConfigs(
                externalMusicCandidateConfigs = 2,
                ownMusicPlaying = false,
                withinOwnTransitionGraceWindow = false,
                systemMusicActive = false
            )
        )
    }
}
