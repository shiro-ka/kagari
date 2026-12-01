package dev.dimension.flare.ui.presenter.profile

import dev.dimension.flare.ui.model.UiRelation
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.takeSuccess

internal fun kagariProfileSourceActive(relation: UiState<UiRelation>): Boolean = relation.takeSuccess()?.blocking != true
