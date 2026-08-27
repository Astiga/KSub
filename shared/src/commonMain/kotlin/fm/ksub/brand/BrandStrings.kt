package fm.ksub.brand

import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.all_music_folders
import fm.ksub.shared.generated.resources.carousel_all_music_folders
import fm.ksub.shared.generated.resources.empty_music_folders
import fm.ksub.shared.generated.resources.filter_music_folder
import fm.ksub.shared.generated.resources.prompt_password
import fm.ksub.shared.generated.resources.prompt_username
import fm.ksub.shared.generated.resources.selected_music_folder
import org.jetbrains.compose.resources.StringResource

/**
 * Every user-facing string whose wording varies by brand.
 *
 * ksub's `strings.xml` is inherited wholesale by every overlay, and Compose Resources generates a
 * per-module `Res` with no `res/`-style merge step — so an overlay **cannot** override a string by
 * key. Anything a brand words differently must therefore appear here.
 *
 * Deliberately one flat interface rather than a type per concept: the forked set stays enumerable
 * in a single place (which is what makes it guardable), and there is never a question about
 * whether a new string deserves its own interface. Add a member, prefixed by concept.
 *
 * Held as [StringResource] rather than [String] so each brand's copy stays localisable, matching
 * how [BrandConfig] already carries brand drawables.
 */
interface BrandStrings {
    /** Accessibility label on the browse music-folder filter control. */
    val musicFolderFilter: StringResource
    /** The unfiltered music-folder option — both the chip label and the first menu item. */
    val musicFolderAll: StringResource
    /** Accessibility label on the tick beside the selected music folder. */
    val musicFolderSelected: StringResource
    /** Library carousel heading for music folders. */
    val musicFolderCarouselTitle: StringResource
    /** Empty-state copy when the server has no music folders configured. */
    val musicFolderEmpty: StringResource
    /** Login screen: label on the account-identifier field. */
    val loginUsernameLabel: StringResource
    /** Login screen: label on the password field. */
    val loginPasswordLabel: StringResource
}

/**
 * KSub's generic Subsonic vocabulary, and the base every overlay extends.
 *
 * `open` so a brand overrides only the strings it actually forks and inherits the rest — the
 * unoverridden members are the record of what that brand considers generic.
 */
open class KSubBrandStrings : BrandStrings {
    override val musicFolderFilter: StringResource = Res.string.filter_music_folder
    override val musicFolderAll: StringResource = Res.string.all_music_folders
    override val musicFolderSelected: StringResource = Res.string.selected_music_folder
    override val musicFolderCarouselTitle: StringResource = Res.string.carousel_all_music_folders
    override val musicFolderEmpty: StringResource = Res.string.empty_music_folders
    override val loginUsernameLabel: StringResource = Res.string.prompt_username
    override val loginPasswordLabel: StringResource = Res.string.prompt_password

    /** The instance [BrandConfig] falls back to when a brand overrides nothing. */
    object Default : KSubBrandStrings()
}
