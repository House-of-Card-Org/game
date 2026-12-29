package org.houseofcards.game.model

import org.houseofcards.core.*
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

@JsonSerializable
class MApplicationState(
    @all:JsonProperty
    val meta: MMetaState = MMetaState(),
) {
    companion object {
        fun load(): MApplicationState {
            if (!File("state.json").exists())
                return MApplicationState()
            val text = FileInputStream("state.json").use {
                it.bufferedReader().readText()
            }
            val json = parseJson(text)
            return json.fromJson()
        }

        fun store(state: MApplicationState) {
            val json = state.toJson()
            val text = json.toJson()
            FileOutputStream("state.json").use {
                val writer = it.bufferedWriter()
                writer.write(text)
                writer.flush()
            }
        }
    }

    var dirty: Boolean = true
    var run: MRunState? = null
    var round: MRoundState? = null

    val inRun: Boolean
        get() = run != null
    val inRound: Boolean
        get() = round != null
    val inGame: Boolean
        get() = run != null || round != null

    fun store() {
        store(this)
    }
}
