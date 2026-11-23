package org.houseofcards

import com.codedisaster.steamworks.SteamAPI
import com.codedisaster.steamworks.SteamLibraryLoaderLwjgl3
import org.houseofcards.engine.*
import org.houseofcards.engine.ecs.*
import org.houseofcards.engine.gl.GlProgram
import org.houseofcards.engine.gl.GlShader
import org.houseofcards.engine.gl.program
import org.joml.Matrix4f
import org.joml.Vector4f
import org.lwjgl.glfw.GLFW
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL45.*
import org.lwjgl.opengl.GLUtil
import org.lwjgl.system.MemoryUtil.NULL
import kotlin.time.DurationUnit

fun Entity.hero(
    text: String,
    font: UiValue<Font>,
    sprite: UiValue<Sprite>,
) {
    component(::UiFlexLayout) {
        this.width = UiDimension.Fill
        this.height = UiDimension.Fill
        this.minHeight = UiDimension.Fixed(400.0f)
        this.padding = UiInset(20.0f)
        this.align = UiAlign.Center
        this.justify = UiAlign.Center
    }
    val button = component(::UiButton) {
        this.action = { println("select $text") }
    }

    component(::UiPanel) {
        this.background = {
            when {
                button.pressed -> Vector4f(0.3f)
                button.hovered -> Vector4f(0.5f)
                else -> Vector4f(0.2f)
            }
        }
    }
    component(::UiSprite) {
        this.sprite = sprite
        this.frame = { engine -> engine.count / 4 }
        this.mode = UiSprite.Mode.Fill
    }

    entity {
        component(::UiFlexLayout)
        component(::UiText) {
            this.text = { text }
            this.font = font
            this.scale = 1.5f
        }
    }
}

fun main() {
    SteamAPI.loadLibraries(SteamLibraryLoaderLwjgl3())

    if (SteamAPI.init()) {
        if (SteamAPI.restartAppIfNecessary(480)) {
            println("Steam requested app to restart.")
            return
        }

        if (SteamAPI.isSteamRunning()) {
            println("This app is running with Steam!")
        }
    }

    lateinit var titleFont: Font
    lateinit var textFont: Font

    lateinit var heroSprites: Array<Sprite>

    val sceneMenu = scene {
        lateinit var entityMain: Entity
        lateinit var entityNewGame: Entity
        lateinit var entitySettings: Entity
        lateinit var entityCredits: Entity

        entityMain = entity {
            component(::UiRoot)
            component(::UiFlexLayout) {
                this.padding = UiInset(20.0f)
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
                this.align = UiAlign.Center
                this.justify = UiAlign.Center
            }
            component(::UiPanel) {
                this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
            }

            entity {
                component(::UiFlexLayout) {
                    this.padding = UiInset(bottom = 20.0f)
                }
                component(::UiText) {
                    this.text = { "House of Cards" }
                    this.font = { titleFont }
                    this.scale = 2.5f
                }
            }

            entity {
                component(::UiFlexLayout) {
                    this.padding = UiInset(bottom = 40.0f)
                }
                component(::UiText) {
                    this.text = { engine -> "FPS: ${engine.frequency}" }
                    this.font = { textFont }
                    this.scale = 0.5f
                }
            }

            entity {
                button({ "New Game" }, { textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
                    entityMain.enable = false
                    entityNewGame.enable = true
                }
            }

            entity {
                button({ "Settings" }, { textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
                    entityMain.enable = false
                    entitySettings.enable = true
                }
            }

            entity {
                button({ "Credits" }, { textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) {
                    entityMain.enable = false
                    entityCredits.enable = true
                }
            }

            entity {
                button({ "Exit Game" }, { textFont }, layout = { this.width = UiDimension.Fixed(400.0f) }) { engine ->
                    engine.interrupt()
                }
            }
        }

        entityNewGame = entity {
            this.enable = false

            component(::UiRoot)
            component(::UiFlexLayout) {
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(20.0f)
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
            }
            component(::UiPanel) {
                this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
            }

            entity {
                component(::UiFlexLayout) {
                    this.width = UiDimension.Fill
                    this.direction = UiDirection.Horizontal
                    this.align = UiAlign.Center
                    this.justify = UiAlign.SpaceBetween
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { "Select your Hero" }
                        this.font = { titleFont }
                        this.scale = 2.0f
                    }
                }

                entity {
                    button({ "Back" }, { textFont }) {
                        entityMain.enable = true
                        entityNewGame.enable = false
                    }
                }
            }

            entity {
                component(::UiFlexLayout)
                component(::UiText) {
                    this.text = { engine -> "FPS: ${engine.frequency}" }
                    this.font = { textFont }
                    this.scale = 0.5f
                }
            }

            entity {
                component(::UiScrollLayout) {
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                    this.direction = UiDirection.Vertical
                }

                entity {
                    component(::UiGridLayout) {
                        this.width = UiDimension.Fill
                        this.height = UiDimension.Fill
                        this.columns = UiGridColumns.Adaptive(300.0f)
                        this.gap.set(20.0f)
                    }

                    for (i in 0 until 24) {
                        entity {
                            hero(
                                "Hero ${i + 1}",
                                { titleFont },
                                { heroSprites[i % heroSprites.size] },
                            )
                        }
                    }
                }
            }
        }

        entitySettings = entity {
            this.enable = false

            component(::UiRoot)
            component(::UiFlexLayout) {
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(20.0f)
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
            }
            component(::UiPanel) {
                this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
            }

            entity {
                component(::UiFlexLayout) {
                    this.width = UiDimension.Fill
                    this.direction = UiDirection.Horizontal
                    this.align = UiAlign.Center
                    this.justify = UiAlign.SpaceBetween
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { "Settings" }
                        this.font = { titleFont }
                        this.scale = 2.0f
                    }
                }

                entity {
                    button({ "Back" }, { textFont }) {
                        entityMain.enable = true
                        entitySettings.enable = false
                    }
                }
            }

            entity {
                component(::UiFlexLayout)
                component(::UiText) {
                    this.text = { engine -> "FPS: ${engine.frequency}" }
                    this.font = { textFont }
                    this.scale = 0.5f
                }
            }

            entity {
                component(::UiFlexLayout) {
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                    this.direction = UiDirection.Vertical
                    this.gap = 20.0f
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { "TODO" }
                        this.font = { textFont }
                    }
                }
            }
        }

        entityCredits = entity {
            this.enable = false

            component(::UiRoot)
            component(::UiFlexLayout) {
                this.width = UiDimension.Fill
                this.height = UiDimension.Fill
                this.padding = UiInset(20.0f)
                this.direction = UiDirection.Vertical
                this.gap = 20.0f
            }
            component(::UiPanel) {
                this.background = { Vector4f(0.0f, 0.0f, 0.0f, 0.5f) }
            }

            entity {
                component(::UiFlexLayout) {
                    this.width = UiDimension.Fill
                    this.direction = UiDirection.Horizontal
                    this.align = UiAlign.Center
                    this.justify = UiAlign.SpaceBetween
                }

                entity {
                    component(::UiFlexLayout)
                    component(::UiText) {
                        this.text = { "Credits" }
                        this.font = { titleFont }
                        this.scale = 2.0f
                    }
                }

                entity {
                    button({ "Back" }, { textFont }) {
                        entityMain.enable = true
                        entityCredits.enable = false
                    }
                }
            }

            entity {
                component(::UiFlexLayout)
                component(::UiText) {
                    this.text = { engine -> "FPS: ${engine.frequency}" }
                    this.font = { textFont }
                    this.scale = 0.5f
                }
            }

            entity {
                component(::UiScrollLayout) {
                    this.width = UiDimension.Fill
                    this.height = UiDimension.Fill
                    this.direction = UiDirection.Vertical
                }

                entity {
                    component(::UiFlexLayout) {
                        this.width = UiDimension.Fill
                        this.height = UiDimension.Fill
                    }
                    component(::UiText) {
                        this.text = {
                            """
                                Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet. Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet. Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet.
                                
                                Duis autem vel eum iriure dolor in hendrerit in vulputate velit esse molestie consequat, vel illum dolore eu feugiat nulla facilisis at vero eros et accumsan et iusto odio dignissim qui blandit praesent luptatum zzril delenit augue duis dolore te feugait nulla facilisi. Lorem ipsum dolor sit amet, consectetuer adipiscing elit, sed diam nonummy nibh euismod tincidunt ut laoreet dolore magna aliquam erat volutpat.
                                
                                Ut wisi enim ad minim veniam, quis nostrud exerci tation ullamcorper suscipit lobortis nisl ut aliquip ex ea commodo consequat. Duis autem vel eum iriure dolor in hendrerit in vulputate velit esse molestie consequat, vel illum dolore eu feugiat nulla facilisis at vero eros et accumsan et iusto odio dignissim qui blandit praesent luptatum zzril delenit augue duis dolore te feugait nulla facilisi.
                                
                                Nam liber tempor cum soluta nobis eleifend option congue nihil imperdiet doming id quod mazim placerat facer possim assum. Lorem ipsum dolor sit amet, consectetuer adipiscing elit, sed diam nonummy nibh euismod tincidunt ut laoreet dolore magna aliquam erat volutpat. Ut wisi enim ad minim veniam, quis nostrud exerci tation ullamcorper suscipit lobortis nisl ut aliquip ex ea commodo consequat.
                            """.trimIndent()
                        }
                        this.font = { textFont }
                    }
                }
            }
        }
    }

    val engine = engine("House of Cards") {
        lateinit var programShaded: GlProgram
        lateinit var programFont: GlProgram
        lateinit var programFlat: GlProgram

        lateinit var meshCube: Mesh
        lateinit var meshPlane: Mesh

        var angleX = 0.0
        var angleY = 0.0

        onStart {
            window.setSwapInterval(0)
            window.createCapabilities()

            GLUtil.setupDebugMessageCallback()

            glEnable(GL_DEBUG_OUTPUT)
            glEnable(GL_DEBUG_OUTPUT_SYNCHRONOUS)

            glEnable(GL_MULTISAMPLE)

            window.show()

            window.onPointer { location, delta, button, action ->
                val scrolling = sceneMenu.scroll(this, location, delta)
                val interacting = sceneMenu.interact(this, location, button, action)

                when {
                    interacting -> window.setCursor(GLFW.GLFW_POINTING_HAND_CURSOR)
                    scrolling -> window.setCursor(GLFW.GLFW_RESIZE_ALL_CURSOR)
                    else -> window.setCursor(GLFW.GLFW_ARROW_CURSOR)
                }
            }

            val objectCube = resource("object.cube.obj")
                .load()
                .use { ObjectFile.load(it) }
            val objectPlane = resource("object.plane.obj")
                .load()
                .use { ObjectFile.load(it) }

            programShaded = program {
                attach(GlShader.Type.Vertex) {
                    val string = resource("shader.primary.vertex.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.primary.fragment.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            programFont = program {
                attach(GlShader.Type.Vertex) {
                    val string = resource("shader.font.vertex.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.font.fragment.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            programFlat = program {
                attach(GlShader.Type.Vertex) {
                    val string = resource("shader.primary.vertex.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                attach(GlShader.Type.Fragment) {
                    val string = resource("shader.flat.fragment.glsl")
                        .load()
                        .use { it.bufferedReader().readText() }

                    source(string)
                    compile()
                }

                link()
                validate()
            }

            meshCube = objectCube.generate()
            meshPlane = objectPlane.generate()

            resource("font.astro-space.ttf")
                .load()
                .use { titleFont = Font.load(it, 64, 0.5f) }

            resource("font.montserrat.ttf")
                .load()
                .use { textFont = Font.load(it, 64, 0.5f) }

            heroSprites = arrayOf(
                Sprite.load(this, "drawable.player.idle"),
                Sprite.load(this, "drawable.player.run"),
                Sprite.load(this, "drawable.player.roll"),
                Sprite.load(this, "drawable.player.crouch-walk"),
                Sprite.load(this, "drawable.player.attack-no-movement"),
                Sprite.load(this, "drawable.player.attack-combo-no-movement"),
            )

            program.shaded = programShaded
            program.font = programFont
            program.flat = programFlat

            mesh.cube = meshCube
            mesh.plane = meshPlane
        }

        onFrame {
            glViewport(0, 0, window.viewport.x, window.viewport.y)

            angleX += delta.toDouble(DurationUnit.SECONDS) * 0.23f
            angleY += delta.toDouble(DurationUnit.SECONDS) * 0.57f
        }

        onStop {
            programShaded.close()
            programFont.close()
            programFlat.close()

            meshCube.close()
            meshPlane.close()

            titleFont.close()
            textFont.close()

            for (sprite in heroSprites)
                sprite.close()
        }

        layer(true) {
            glClearColor(0.05f, 0.05f, 0.05f, 1.0f)
            glClearDepthf(1.0f)

            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
        }

        layer(true) {
            glEnable(GL_BLEND)
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            programShaded.bind {
                programShaded.uniform(
                    "u_model",
                    false,
                    Matrix4f()
                        .translate(0.0f, 0.0f, -2.0f)
                        .rotate(angleY.toFloat(), 0f, 1f, 0f)
                        .rotate(angleX.toFloat(), 1f, 0f, 0f)
                        .translate(-0.5f, -0.5f, -0.5f),
                )
                programShaded.uniform(
                    "u_projection",
                    false,
                    window.perspectiveProjection,
                )

                programShaded.uniform("u_bound", 0)
                programShaded.uniform("u_color", Vector4f(1.0f))

                meshCube.bind { _, mesh ->
                    glDrawElements(
                        GL_TRIANGLES,
                        mesh.count,
                        GL_UNSIGNED_INT,
                        NULL,
                    )
                }
            }

            glDisable(GL_BLEND)
            glDisable(GL_DEPTH_TEST)
            glDisable(GL_CULL_FACE)
        }

        layer(true) {
            glEnable(GL_BLEND)

            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

            sceneMenu.layout(this)
            sceneMenu.draw(this, programFlat, meshPlane)

            glDisable(GL_BLEND)
        }
    }

    engine.use(Engine::run)
}
