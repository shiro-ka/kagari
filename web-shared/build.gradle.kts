import dev.dimension.flare.buildlogic.FlarePlatform
import dev.dimension.flare.buildlogic.flare
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    id("dev.dimension.flare.multiplatform-library")
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.ksp)
}

val webPresenterManifest = layout.buildDirectory.file("generated/web-presenters/manifest/flare-web-presenters.json")
val webPresenterTsDir = layout.buildDirectory.dir("generated/web-presenters/ts")
val webPresenterTsGenerator = rootProject.layout.projectDirectory.file("web/scripts/generate-presenters.mjs")
val webSharedTypeScriptDeclarations = layout.projectDirectory.file("src/wasmJsMain/types/flare.d.mts")

kotlin {
    flare {
        namespace = "dev.dimension.flare.web.shared"
        platforms(
            FlarePlatform.WEB,
        )
        ksp(projects.webPresenterProcessor)
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("flare")
        browser()
        binaries.library()
        generateTypeScriptDefinitions()
    }

    sourceSets {
        val wasmJsMain by getting {
            dependencies {
                implementation(projects.shared)
                implementation(projects.feature.login)
                implementation(projects.feature.subscription)
                implementation(projects.feature.tab)
                implementation(projects.social.bluesky)
                implementation(projects.social.mastodon)
                implementation(projects.social.misskey)
                implementation(projects.social.pixiv)
                implementation(projects.social.xqt)
                implementation(dependencies.platform(libs.compose.bom))
                implementation(libs.compose.runtime)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.immutable)
                implementation(libs.kotlinx.serialization.json)
                implementation(dependencies.platform(libs.koin.bom))
                implementation(libs.koin.core)
                implementation(libs.koin.annotations)
            }
        }
    }
}

ksp {
    arg("webPresenterManifestPath", webPresenterManifest.get().asFile.absolutePath)
    arg(
        "webPresenterTypes",
        listOf(
            "dev.dimension.flare.ui.presenter.EnvironmentSettingsPresenter",
            "dev.dimension.flare.ui.presenter.SettingsPresenter",
            "dev.dimension.flare.ui.presenter.WebDataTransferPresenter",
            "dev.dimension.flare.ui.presenter.WebLocalFilterPresenter",
            "dev.dimension.flare.ui.presenter.home.rss.EditRssSourcePresenter",
            "dev.dimension.flare.ui.presenter.home.rss.RssSourcesPresenter",
            "dev.dimension.flare.ui.presenter.settings.AiConfigPresenter",
            "dev.dimension.flare.ui.presenter.settings.AiTranslationTestPresenter",
            "dev.dimension.flare.ui.presenter.settings.AppearancePresenter",
            "dev.dimension.flare.ui.presenter.settings.AccountsPresenter",
            "dev.dimension.flare.ui.presenter.settings.StoragePresenter",
            "dev.dimension.flare.ui.presenter.settings.DevModePresenter",
            "dev.dimension.flare.ui.presenter.settings.LocalCacheSearchPresenter",
            "dev.dimension.flare.ui.presenter.compose.ComposePresenter",
            "dev.dimension.flare.ui.presenter.compose.KagariWebDraftBoxPresenter",
            "dev.dimension.flare.ui.presenter.media.KagariWebImageTranslationPresenter",
            "dev.dimension.flare.ui.presenter.media.KagariWebImageTranslationSettingsPresenter",
            "dev.dimension.flare.ui.presenter.compose.WebEmojiHistoryPresenter",
            "dev.dimension.flare.ui.presenter.login.NodeInfoPresenter",
            "dev.dimension.flare.ui.presenter.login.WebLoginFlowPresenter",
            "dev.dimension.flare.ui.presenter.login.KagariReloginMethodPresenter",
            "dev.dimension.flare.ui.presenter.login.BlueskyLoginExtendPresenter",
            "dev.dimension.flare.ui.presenter.HomeTabsPresenter",
            "dev.dimension.flare.ui.presenter.HomeTimelineWithTabsPresenter",
            "dev.dimension.flare.ui.presenter.WebTimelineItemPresenter",
            "dev.dimension.flare.ui.presenter.home.HomeTabSettingsPresenter",
            "dev.dimension.flare.ui.screen.settings.AllTabsPresenter",
            "dev.dimension.flare.ui.presenter.home.WebDeepLinkPresenter",
            "dev.dimension.flare.ui.presenter.home.DiscoverPresenter",
            "dev.dimension.flare.ui.presenter.home.SearchPresenter",
            "dev.dimension.flare.ui.presenter.home.KagariWebSearchTabsPresenter",
            "dev.dimension.flare.ui.presenter.home.KagariWebSearchTabsEditPresenter",
            "dev.dimension.flare.ui.presenter.home.KagariDecksPresenter",
            "dev.dimension.flare.ui.presenter.home.AllNotificationPresenter",
            "dev.dimension.flare.ui.presenter.home.AllNotificationBadgePresenter",
            "dev.dimension.flare.ui.presenter.home.SecondaryTabsPresenter",
            "dev.dimension.flare.ui.presenter.home.TimelinePresenter",
            "dev.dimension.flare.ui.presenter.profile.ProfilePresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariProfileListPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariMadoPresenter",
            "dev.dimension.flare.ui.presenter.dm.KagariSendViaChatPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariPixivBookmarkPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariPostEditPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariPostVersionsPresenter",
            "dev.dimension.flare.ui.presenter.KagariMadoVoicePresenter",
            "dev.dimension.flare.ui.presenter.KagariTokimekiPollPresenter",
            "dev.dimension.flare.ui.presenter.KagariMisskeyUrlPreviewPresenter",
            "dev.dimension.flare.ui.presenter.home.misskey.KagariWebAntennasPresenter",
            "dev.dimension.flare.ui.presenter.home.misskey.KagariWebChannelsPresenter",
            "dev.dimension.flare.ui.presenter.home.misskey.KagariAntennaTimelinePresenter",
            "dev.dimension.flare.ui.presenter.home.misskey.KagariChannelTimelinePresenter",
            "dev.dimension.flare.ui.presenter.profile.ProfileWithUserNameAndHostPresenter",
            "dev.dimension.flare.ui.presenter.profile.BlockUserPresenter",
            "dev.dimension.flare.ui.presenter.profile.UnblockUserPresenter",
            "dev.dimension.flare.ui.presenter.profile.MuteUserPresenter",
            "dev.dimension.flare.ui.presenter.profile.UnmuteUserPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariFollowListPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariBlueskyWebProfileEditPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariTwitterWebProfileEditPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariWebStarterPackPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariWebMuteWordsPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariModListPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariModListsPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariWebModerationListPresenter",
            "dev.dimension.flare.ui.presenter.profile.KagariWebContentFiltersPresenter",
            "dev.dimension.flare.ui.presenter.settings.KagariWebLinkPickerPresenter",
            "dev.dimension.flare.ui.presenter.settings.KagariWebLinkOpenDefaultsPresenter",
            "dev.dimension.flare.ui.presenter.home.bluesky.KagariWebFeedsPresenter",
            "dev.dimension.flare.ui.presenter.home.bluesky.KagariWebFeedPresenter",
            "dev.dimension.flare.ui.presenter.media.KagariUgoiraPresenter",
            "dev.dimension.flare.ui.presenter.list.AllListPresenter",
            "dev.dimension.flare.ui.presenter.list.KagariListTimelinePresenter",
            "dev.dimension.flare.ui.presenter.list.ListInfoPresenter",
            "dev.dimension.flare.ui.presenter.dm.DMListPresenter",
            "dev.dimension.flare.ui.presenter.dm.KagariWebDMRequestsPresenter",
            "dev.dimension.flare.ui.presenter.dm.DMConversationPresenter",
            "dev.dimension.flare.ui.presenter.dm.UserDMConversationPresenter",
            "dev.dimension.flare.ui.presenter.status.action.DeleteStatusPresenter",
            "dev.dimension.flare.ui.presenter.status.action.AddReactionPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariHideReplyPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariPinPostPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariMuteThreadPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariDetachQuotePresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariFeedFeedbackPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariWebHeartReactionPresenter",
            "dev.dimension.flare.ui.presenter.status.action.KagariInteractionGatePresenter",
            "dev.dimension.flare.ui.presenter.KagariReportPresenter",
            "dev.dimension.flare.ui.presenter.status.action.MastodonReportPresenter",
            "dev.dimension.flare.ui.presenter.status.action.MisskeyReportPresenter",
            "dev.dimension.flare.ui.presenter.status.StatusContextPresenter",
        ).joinToString(","),
    )
}

val generateWebPresenterTs by tasks.registering(Exec::class) {
    dependsOn(tasks.named("kspKotlinWasmJs"))

    inputs.file(webPresenterManifest)
    inputs.file(webPresenterTsGenerator)
    outputs.dir(webPresenterTsDir)

    commandLine(
        "node",
        webPresenterTsGenerator.asFile.absolutePath,
        webPresenterManifest.get().asFile.absolutePath,
        webPresenterTsDir.get().asFile.absolutePath,
    )
}

tasks.matching {
    it.name == "wasmJsBrowserDevelopmentLibraryDistribution" ||
        it.name == "wasmJsBrowserProductionLibraryDistribution"
}.configureEach {
    dependsOn(generateWebPresenterTs)
}

val copyDevelopmentLibraryTypeScriptDeclarations =
    tasks.register<Copy>("copyDevelopmentLibraryTypeScriptDeclarations") {
        from(webSharedTypeScriptDeclarations)
        into(layout.buildDirectory.dir("dist/wasmJs/developmentLibrary"))
    }

val copyProductionLibraryTypeScriptDeclarations =
    tasks.register<Copy>("copyProductionLibraryTypeScriptDeclarations") {
        from(webSharedTypeScriptDeclarations)
        into(layout.buildDirectory.dir("dist/wasmJs/productionLibrary"))
    }

tasks.named("wasmJsBrowserDevelopmentLibraryDistribution") {
    finalizedBy(copyDevelopmentLibraryTypeScriptDeclarations)
}

tasks.named("wasmJsBrowserProductionLibraryDistribution") {
    finalizedBy(copyProductionLibraryTypeScriptDeclarations)
}
