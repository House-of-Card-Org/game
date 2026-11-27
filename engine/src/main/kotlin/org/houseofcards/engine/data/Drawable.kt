package org.houseofcards.engine.data

import org.houseofcards.engine.resource.DrawableResource
import java.awt.image.BufferedImage
import java.io.InputStream
import javax.imageio.ImageIO

class Drawable(
    val image: BufferedImage,
    val cols: Int,
    val rows: Int,
) {
    companion object {
        fun load(
            descriptor: DrawableResource.Descriptor,
            stream: InputStream,
        ): Drawable {
            val image = ImageIO.read(stream)

            return Drawable(
                image,
                descriptor.cols,
                descriptor.rows,
            )
        }
    }
}
