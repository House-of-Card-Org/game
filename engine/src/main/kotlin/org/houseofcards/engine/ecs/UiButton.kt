package org.houseofcards.engine.ecs

import org.houseofcards.engine.Engine

class UiButton(
    override val entity: EntityId,
) : Component {

    var enabled: Boolean = true
    var hovered: Boolean = false
    var pressed: Boolean = false

    var action: (Engine) -> Unit = {}
}
