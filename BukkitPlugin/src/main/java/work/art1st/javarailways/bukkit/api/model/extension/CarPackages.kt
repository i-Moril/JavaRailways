@file:JvmName("CarPackages")

package work.art1st.javarailways.bukkit.api.model.extension

import work.art1st.javarailways.core.api.physics.train.CarFrameSnapshot
import work.art1st.javarailways.core.api.physics.train.CarFrameResources
import work.art1st.javarailways.core.api.physics.train.Car

/** An extension's immutable resources and the package-local car name used in package files. */
class CarPackageConfig(val carModelName: String, val resources: PartExtensionResources)

/** Lookup from the latest published car frame. */
fun Car.packageConfig(extensionId: String): CarPackageConfig? = frame?.packageConfig(extensionId)

/** Reads only the resources captured with this exact publication, including after a reload or transfer. */
fun CarFrameSnapshot.packageConfig(extensionId: String): CarPackageConfig? =
    (packageResources as? CapturedCarPackage)?.config(extensionId)

internal class CapturedCarPackage(
    localModelName: String,
    extensions: Map<String, PartExtensionResources>
) : CarFrameResources {
    private val configs = extensions.mapValues { (_, files) -> CarPackageConfig(localModelName, files) }

    fun config(extensionId: String): CarPackageConfig? = configs[extensionId]
}
