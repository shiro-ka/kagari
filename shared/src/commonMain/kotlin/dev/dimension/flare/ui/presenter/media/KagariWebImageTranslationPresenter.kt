package dev.dimension.flare.ui.presenter.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import dev.dimension.flare.data.datastore.AppDataStore
import dev.dimension.flare.data.datastore.model.AppSettings
import dev.dimension.flare.data.datastore.model.ImageTranslationConfig
import dev.dimension.flare.data.datastore.model.ImageTranslationProvider
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.ui.presenter.settings.ImageTranslationSettingsPresenter
import dev.dimension.flare.web.shared.WebPresenter

@Immutable
public data class KagariWebImageTranslationItem(
    val url: String,
    val loading: Boolean,
    val showingTranslated: Boolean,
    val translatedUrl: String?,
    val translatedWidth: Double?,
    val translatedHeight: Double?,
    val errorCode: String?,
)

@Immutable
public interface KagariWebImageTranslationState {
    public val configured: Boolean
    public val serviceUrl: String?
    public val items: List<KagariWebImageTranslationItem>

    public fun toggle(media: UiMedia.Image)

    public fun regenerate(media: UiMedia.Image)

    public fun clearError(media: UiMedia.Image)
}

@WebPresenter("kagariImageTranslation")
public class KagariWebImageTranslationPresenter(
    private val accountType: AccountType?,
) : PresenterBase<KagariWebImageTranslationState>() {
    private val store by koinInject<AppDataStore>()

    @Composable
    override fun body(): KagariWebImageTranslationState {
        val state = remember { ImageTranslationPresenter(accountType) }.body()
        val appSettings by store.appSettingsStore.data.collectAsState(AppSettings(version = ""))
        val tracked = remember { mutableMapOf<String, UiMedia.Image>() }
        val items =
            tracked.values.map { media ->
                val item = state.item(media)
                KagariWebImageTranslationItem(
                    url = media.url,
                    loading = item.loading,
                    showingTranslated = item.showingTranslated && item.translated != null,
                    translatedUrl = item.translated?.url,
                    translatedWidth = item.translated?.width?.toDouble(),
                    translatedHeight = item.translated?.height?.toDouble(),
                    errorCode = item.error?.name,
                )
            }
        return object : KagariWebImageTranslationState {
            override val configured: Boolean = state.configured
            override val serviceUrl: String? = appSettings.imageTranslationConfig.resolved(appSettings.aiConfig).serviceUrl()
            override val items: List<KagariWebImageTranslationItem> = items

            override fun toggle(media: UiMedia.Image) {
                tracked[media.url] = media
                state.toggle(media)
            }

            override fun regenerate(media: UiMedia.Image) {
                tracked[media.url] = media
                state.regenerate(media)
            }

            override fun clearError(media: UiMedia.Image) {
                state.clearError(media)
            }
        }
    }
}

@Immutable
public data class KagariWebImageTranslationField(
    val id: String,
    val title: String,
    val value: String,
    val placeholder: String,
    val secret: Boolean,
    val multiline: Boolean,
    val choices: List<String>,
    val choiceTitles: List<String>,
)

@Immutable
public interface KagariWebImageTranslationSettingsState {
    public val provider: ImageTranslationProvider
    public val providers: List<ImageTranslationProvider>
    public val providerTitles: List<String>
    public val canUseSharedConfig: Boolean
    public val useSharedConfig: Boolean
    public val configured: Boolean
    public val serviceUrl: String?
    public val fields: List<KagariWebImageTranslationField>

    public fun selectProvider(provider: ImageTranslationProvider)

    public fun setUseSharedConfig(value: Boolean)

    public fun setField(
        id: String,
        value: String,
    )
}

@WebPresenter("kagariImageTranslationSettings")
public class KagariWebImageTranslationSettingsPresenter : PresenterBase<KagariWebImageTranslationSettingsState>() {
    @Composable
    override fun body(): KagariWebImageTranslationSettingsState {
        val state = remember { ImageTranslationSettingsPresenter() }.body()
        val config = state.config
        val editable = config.editableFields.map { it.id }.toSet()
        val fields =
            state.fields
                .filter { it.id in editable }
                .map { field ->
                    val choices = (field.choices + field.suggestions).distinct()
                    KagariWebImageTranslationField(
                        id = field.id,
                        title = field.title,
                        value = config.value(field.id),
                        placeholder = field.placeholder,
                        secret = field.secret || field.id == "apiKey" || field.id == "secretKey",
                        multiline = field.multiline,
                        choices = choices,
                        choiceTitles = choices.map(field::choiceTitle),
                    )
                }
        return object : KagariWebImageTranslationSettingsState {
            override val provider: ImageTranslationProvider = config.provider
            override val providers: List<ImageTranslationProvider> = state.providers
            override val providerTitles: List<String> = state.providers.map { it.title }
            override val canUseSharedConfig: Boolean = config.provider == ImageTranslationProvider.OpenAIImages
            override val useSharedConfig: Boolean = state.useSharedConfig
            override val configured: Boolean = config.configured
            override val serviceUrl: String? = config.serviceUrl()
            override val fields: List<KagariWebImageTranslationField> = fields

            override fun selectProvider(provider: ImageTranslationProvider) {
                state.selectProvider(provider)
            }

            override fun setUseSharedConfig(value: Boolean) {
                state.setUseSharedConfig(value)
            }

            override fun setField(
                id: String,
                value: String,
            ) {
                state.setField(id, value)
            }
        }
    }
}

private fun ImageTranslationConfig.serviceUrl(): String? =
    when (provider) {
        ImageTranslationProvider.Disabled -> null
        ImageTranslationProvider.Tencent -> "https://tmt.tencentcloudapi.com/"
        else -> value("baseUrl").takeIf { it.isNotBlank() }
    }
