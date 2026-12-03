package work.art1st.javarailways.basic.api.ato

import work.art1st.javarailways.core.api.control.PreparedControllerStateUpdate

/** First-party capability for preparing a live controller's replacement configuration. */
interface TrainConfigurationController {
    /**
     * Call on the simulation owner with physics excluded. Preparation leaves live controller and
     * device state intact. Core installs the returned updates in order after the enclosing
     * operation finishes preparing.
     *
     * @param trainProfile validated replacement train parameters in SI units.
     * @param carProfiles replacement parameters in the current exact-car order.
     * @return ordered uninstalled state updates for the current controller.
     */
    fun prepareConfigurationChange(
        trainProfile: TrainDynamicsProfile,
        carProfiles: List<CarDynamicsProfile>
    ): List<PreparedControllerStateUpdate>
}
