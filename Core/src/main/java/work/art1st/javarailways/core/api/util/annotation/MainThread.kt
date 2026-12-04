package work.art1st.javarailways.core.api.util.annotation

/**
 * The operation requires the railway host's main or simulation owner context.
 * On Folia, callers accessing an entity or region must also own that entity or region.
 *
 * This annotation is documentation only; callers must arrange scheduling themselves. Selected
 * implementations additionally enforce the contract with
 * [work.art1st.javarailways.core.api.threading.ThreadGuard].
 */
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.FIELD,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.LOCAL_VARIABLE,
    AnnotationTarget.VALUE_PARAMETER,
)
@Retention(AnnotationRetention.BINARY)
annotation class MainThread()
