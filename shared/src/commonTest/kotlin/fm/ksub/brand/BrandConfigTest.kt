package fm.ksub.brand

import androidx.compose.ui.text.input.KeyboardType
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.all_music_folders
import fm.ksub.shared.generated.resources.carousel_all_music_folders
import fm.ksub.shared.generated.resources.empty_music_folders
import fm.ksub.shared.generated.resources.filter_music_folder
import fm.ksub.shared.generated.resources.ic_placeholder_generic
import fm.ksub.shared.generated.resources.ic_placeholder_generic_light
import fm.ksub.shared.generated.resources.prompt_password
import fm.ksub.shared.generated.resources.prompt_username
import fm.ksub.shared.generated.resources.selected_music_folder
import fm.ksub.di.brandModule
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class BrandConfigTest {

    @Test
    fun ksubBrandConfig_hasGenericDefaults() {
        val brand = KSubBrandConfig()
        assertEquals("KSub", brand.serviceName)
        assertEquals("KSub", brand.clientName)
        assertEquals(Res.drawable.ic_placeholder_generic, brand.coverArtPlaceholder)
        assertNull(brand.loginWordmark)
    }

    @Test
    fun brandModule_bindsKSubBrandConfig() {
        val koin = koinApplication { modules(brandModule) }.koin
        val brand = koin.get<BrandConfig>()
        assertEquals("KSub", brand.serviceName)
        assertEquals(Res.drawable.ic_placeholder_generic, brand.coverArtPlaceholder)
    }

    // KSub has no pinned brand palette — MusicAppTheme falls through to the
    // M3 Baseline scheme for whichever mode the system setting selects.
    @Test
    fun ksubBrandConfig_pinsNoPalette() {
        val brand = KSubBrandConfig()
        assertNull(brand.lightColorScheme)
        assertNull(brand.darkColorScheme)
    }

    // KSub follows the system light/dark setting, so the generic placeholder needs a light
    // variant or missing cover art is a dark block on a light screen.
    @Test
    fun ksubBrandConfig_hasLightPlaceholderVariant() {
        assertEquals(
            Res.drawable.ic_placeholder_generic_light, KSubBrandConfig().coverArtPlaceholderLight
        )
    }

    // KSub keeps the generic Subsonic vocabulary. Guards against an over-correction to a brand's
    // own wording, which belongs in that brand's overlay.
    @Test
    fun ksubBrandConfig_usesMusicFolderVocabulary() {
        val strings = KSubBrandConfig().strings
        assertEquals(Res.string.filter_music_folder, strings.musicFolderFilter)
        assertEquals(Res.string.all_music_folders, strings.musicFolderAll)
        assertEquals(Res.string.selected_music_folder, strings.musicFolderSelected)
        assertEquals(Res.string.carousel_all_music_folders, strings.musicFolderCarouselTitle)
        assertEquals(Res.string.empty_music_folders, strings.musicFolderEmpty)
    }

    // The shared login screen must not assume a brand's account model. KSub signs in with a
    // Subsonic username, and its password field carries no service-specific 2FA guidance.
    @Test
    fun ksubBrandConfig_usesGenericLoginCopy() {
        val strings = KSubBrandConfig().strings
        assertEquals(Res.string.prompt_username, strings.loginUsernameLabel)
        assertEquals(Res.string.prompt_password, strings.loginPasswordLabel)
    }

    // A Subsonic username is not an email address, so KSub asks for a plain text keyboard.
    @Test
    fun ksubBrandConfig_usesPlainTextKeyboardForUsername() {
        assertEquals(KeyboardType.Text, KSubBrandConfig().loginUsernameKeyboardType)
    }

    @Test
    fun brandConfig_defaultsToKSubVocabularyWhenNotOverridden() {
        assertSame(KSubBrandStrings.Default, FakeBrandConfig().strings)
        assertEquals(KeyboardType.Text, FakeBrandConfig().loginUsernameKeyboardType)
    }
}
