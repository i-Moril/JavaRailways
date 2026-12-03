package work.art1st.javarailways.simpleato.api.atp

import work.art1st.javarailways.core.api.physics.train.Train
import work.art1st.javarailways.simpleato.simpleAtoWorldDataOrNull

/**
 * Whether ATP has an active intervention on this exact train that can accept acknowledgement.
 * This reads the live intervention state independently of the published physics frame.
 */
fun Train.isAtpAcknowledgementRequired(): Boolean =
    world.simpleAtoWorldDataOrNull?.controlRuntime?.isAcknowledgementRequired(this) == true

/**
 * Request acknowledgement of the current ATP intervention on this exact train. Call on the
 * world's owner between physics steps. A true result records the request. ATP can release the
 * brake hold during a subsequent safe check once the train is stopped.
 */
fun Train.acknowledgeAtp(): Boolean =
    world.simpleAtoWorldDataOrNull?.controlRuntime?.acknowledge(this) == true
