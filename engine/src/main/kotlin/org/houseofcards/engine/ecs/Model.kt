package org.houseofcards.engine.ecs

import org.houseofcards.engine.Material
import org.houseofcards.engine.Mesh

class Model(
    override val entity: EntityId,
) : Component {

    var mesh: Mesh? = null
    var material: Material? = null
}
