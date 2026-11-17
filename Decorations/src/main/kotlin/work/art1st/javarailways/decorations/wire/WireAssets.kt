package work.art1st.javarailways.decorations.wire

import work.art1st.javarailways.bukkit.api.model.asset.CompiledModelAsset
import work.art1st.javarailways.bukkit.api.model.asset.ModelAssetImportMode
import work.art1st.javarailways.bukkit.api.model.asset.ModelAssetYamlCompilation
import work.art1st.javarailways.bukkit.api.model.asset.ModelAssetYamlCompiler
import work.art1st.javarailways.bukkit.api.model.asset.ModelAssetYamlSource
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.util.Collections
import java.util.TreeMap

/** Enable-time captured sources and fully compiled pole models, shared as immutable values. */
class WireAssets(scripts: Map<String, String>, poles: Map<String, CompiledModelAsset>) {
    val scripts: Map<String, String> = Collections.unmodifiableMap(TreeMap(scripts))
    val poles: Map<String, CompiledModelAsset> = Collections.unmodifiableMap(TreeMap(poles))

    init {
        require(this.scripts.keys.none { it.isBlank() }) { "Wire script ID must not be blank" }
        require(this.poles.keys.none { it.isBlank() }) { "Wire pole model ID must not be blank" }
    }

    companion object {
        fun load(dataFolder: Path): WireAssets {
            val scripts = capture(dataFolder.resolve("wires/scripts"), ".js")
            val poles = capture(dataFolder.resolve("wires/poles"), ".yml")
            val compiled = ModelAssetYamlCompiler.compile(ModelAssetYamlCompilation(
                "Decorations/wires/poles",
                poles.mapValues { (id, source) -> ModelAssetYamlSource("$id.yml", source) },
                emptyMap(),
                ModelAssetImportMode.MODELS
            ))
            return WireAssets(scripts, compiled)
        }

        private fun capture(directory: Path, extension: String): Map<String, String> {
            if (Files.notExists(directory, NOFOLLOW_LINKS)) return emptyMap()
            require(Files.isDirectory(directory, NOFOLLOW_LINKS)) { "Wire asset directory must be an ordinary directory: $directory" }
            val sources = linkedMapOf<String, String>()
            Files.list(directory).use { children ->
                children.sorted().forEach { file ->
                    val filename = file.fileName.toString()
                    if (filename.endsWith(extension)) {
                        require(Files.isRegularFile(file, NOFOLLOW_LINKS)) { "Wire asset must be an ordinary file: $file" }
                        sources[filename.removeSuffix(extension)] = Files.readString(file)
                    }
                }
            }
            return sources
        }
    }
}
