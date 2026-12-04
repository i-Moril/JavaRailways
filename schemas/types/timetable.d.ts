/** Read-only WebUI authoring types for the sandboxed ScriptWorker DSL. */
interface JavaRailwaysTimetableBuilder {
  setPeriodDays(days: number): this;
  /** Sets the maximum speed in metres per second for one infrastructure line. */
  lineSpeedLimit(lineId: string, maximumSpeedMetersPerSecond: number): this;
  formationEvent(eventId: string, definition: JavaRailwaysFormationEvent): this;
  operationalTrip(tripId: string, definition: JavaRailwaysOperationalTrip): this;
  /** Declares visual-only station lanes for a running graph. */
  diagramLine(lineId: string, options: JavaRailwaysDiagramLineOptions): this;
  service(id: string, build: JavaRailwaysServiceCallback): this;
  service(id: string, selector: JavaRailwaysTrainSelector | null, build: JavaRailwaysServiceCallback): this;
  service(id: string, selector: JavaRailwaysTrainSelector | null, options: JavaRailwaysServiceOptions, build: JavaRailwaysServiceCallback): this;
  takeFromDepot(depotId: string, tick: number): JavaRailwaysAcquisitionSelector;
  takeFromDepot(depotId: string, options: JavaRailwaysDepotSelectorOptions, tick: number): JavaRailwaysAcquisitionSelector;
  takeFromWaypoint(wayPointId: string | readonly string[], tick: number): JavaRailwaysAcquisitionSelector;
  setInitialPosition(trainSelector: JavaRailwaysObjectSelector, wayPointSelector: JavaRailwaysObjectSelector): this;
  /** Selects one exact object name without regular-expression interpretation. */
  named(name: string): JavaRailwaysCombinedSelector;
  /** Selects objects containing every supplied tag. */
  tags(...tags: string[]): JavaRailwaysCombinedSelector;
  and(...selectors: JavaRailwaysObjectSelector[]): JavaRailwaysCombinedSelector;
  or(...selectors: JavaRailwaysObjectSelector[]): JavaRailwaysCombinedSelector;
  not(selector: JavaRailwaysObjectSelector): JavaRailwaysCombinedSelector;
  predicate(typeId: string, parameters: Readonly<Record<string, unknown>>): JavaRailwaysCondition;
  predicate(typeId: string, version: number, parameters: Readonly<Record<string, unknown>>): JavaRailwaysCondition;
  all(...conditions: JavaRailwaysCondition[]): JavaRailwaysCondition;
  any(...conditions: JavaRailwaysCondition[]): JavaRailwaysCondition;
  not(condition: JavaRailwaysCondition): JavaRailwaysCondition;
}
type JavaRailwaysServiceCallback = (service: JavaRailwaysServiceBuilder) => void;
/** A string selects the world-unique, player-assigned train name. */
type JavaRailwaysTrainSelector = string | JavaRailwaysAcquisitionSelector;
interface JavaRailwaysAcquisitionSelector { readonly __javaRailwaysAcquisitionSelector: unique symbol }
type JavaRailwaysObjectSelector = string | JavaRailwaysCombinedSelector;
interface JavaRailwaysCombinedSelector { readonly __javaRailwaysCombinedSelector: unique symbol }
interface JavaRailwaysCondition { readonly __javaRailwaysCondition: unique symbol }
interface JavaRailwaysFormationOutput {
  readonly id: string;
  readonly disposition: { readonly type: 'HOLD'; readonly dutyId?: null } | { readonly type: 'DUTY'; readonly dutyId: string };
}
type JavaRailwaysSplitOutput<Group extends 'FIRST' | 'REST'> = JavaRailwaysFormationOutput & { readonly group: Group };
type JavaRailwaysFormationEvent =
  | {
      readonly kind: 'COUPLE';
      readonly coordinatorDutyId: string;
      readonly approachingDutyId: string;
      readonly stationaryDutyId: string;
      readonly stationaryEnd: 'HEAD' | 'TAIL';
      readonly rendezvous: { readonly approachDestinationId: string; readonly stationaryDestinationId: string };
      readonly maximumApproachSpeedMetersPerSecond: number;
      readonly output: JavaRailwaysFormationOutput;
    }
  | {
      readonly kind: 'SPLIT';
      readonly coordinatorDutyId: string;
      readonly partition: { readonly from: 'HEAD'; readonly firstUnitCount: number };
      readonly outputs:
        | readonly [JavaRailwaysSplitOutput<'FIRST'>, JavaRailwaysSplitOutput<'REST'>]
        | readonly [JavaRailwaysSplitOutput<'REST'>, JavaRailwaysSplitOutput<'FIRST'>];
    };
type JavaRailwaysDisplayValue = string | number | boolean | null | readonly JavaRailwaysDisplayValue[] | { readonly [key: string]: JavaRailwaysDisplayValue };
interface JavaRailwaysOperationalTrip {
  readonly defaults?: Readonly<Record<string, JavaRailwaysDisplayValue>>;
  readonly segments: readonly {
    readonly serviceId: string;
    readonly runId: string;
    /** Selects 1 to 128 distinct positive unit slots. */
    readonly unitSlots: readonly number[];
    readonly unassignedUnits?: false;
  }[];
}
interface JavaRailwaysServiceOptions {
  /** Visual-only running-graph grouping; unrelated to infrastructure LineId. */
  readonly diagramLineId?: string;
  readonly lineDirection?: 'UP' | 'DOWN';
  readonly activation?:
    | { readonly type: 'scheduled' | 'manual' }
    | { readonly type: 'conditional'; readonly condition: JavaRailwaysCondition; readonly falseBehavior?: 'SKIP_CYCLE' | 'WAIT_UNTIL_TRUE' };
}
interface JavaRailwaysServiceBuilder {
  /** Groups generated actions under a presentation-only compiler trace origin. */
  origin(originId: string, build: JavaRailwaysServiceCallback): this;
  /** Declares the exact compiled run scope and its passenger-service status. */
  runSegment(options: JavaRailwaysRunSegmentOptions, build: JavaRailwaysServiceCallback): this;
  check(wayPointId: string): this;
  at(departureTick: number): JavaRailwaysTimedActionBuilder;
  pass(target: string | readonly string[]): this;
  destination(target: string, options?: JavaRailwaysDestinationOptions): this;
  /** Wait for a duration without destination, station, or door semantics. */
  wait(ticks: number): this;
  reverse(): this;
  halt(): this;
}
interface JavaRailwaysRunSegmentOptions {
  readonly runId: string;
  readonly lineId: string;
  /** True for passenger service; false for a non-passenger run. */
  readonly isInService: boolean;
  readonly diagramLineId?: string;
  readonly lineDirection?: 'UP' | 'DOWN';
  readonly calls?: readonly JavaRailwaysRunCall[];
  readonly metadata?: Readonly<Record<string, unknown>>;
}
interface JavaRailwaysRunCall {
  readonly id: string;
  readonly stationId: string;
  readonly destinationId: string;
  readonly status: 'ORIGIN' | 'STOP' | 'PASS' | 'TERMINAL';
  readonly arrivalTick?: number;
  readonly departureTick?: number;
  readonly viaIds?: readonly string[];
}
interface JavaRailwaysDepotSelectorOptions { readonly tags?: readonly string[]; readonly minimumCars?: number; readonly maximumCars?: number; readonly minimumSpeedMetersPerSecond?: number; readonly capabilities?: readonly string[] }
interface JavaRailwaysDepotStorageOptions { readonly stablingPoints?: readonly string[] }
type JavaRailwaysDoorSide = 'NONE' | 'LEFT' | 'RIGHT' | 'BOTH' | 'none' | 'left' | 'right' | 'both';
interface JavaRailwaysDiagramLineOptions {
  readonly upStations: readonly string[];
  readonly downStations: readonly string[];
}
interface JavaRailwaysDestinationOptions {
  /** Visual-only arrival time used by running graphs; it does not schedule runtime actions. */
  readonly arrivalTick?: number;
  readonly minimumDwellTicks?: number;
  readonly stoppingOffsetMetersBefore?: number;
  readonly doorSide?: JavaRailwaysDoorSide;
}
interface JavaRailwaysRuntimeActions { action(typeId: string, parameters: Readonly<Record<string, unknown>>): this }
interface JavaRailwaysTimedActionBuilder {
  pass(target: string | readonly string[]): JavaRailwaysServiceBuilder;
  destination(target: string, options?: JavaRailwaysDestinationOptions): JavaRailwaysServiceBuilder;
  /** Wait for a duration without destination, station, or door semantics. */
  wait(ticks: number): JavaRailwaysServiceBuilder;
  reverse(): JavaRailwaysServiceBuilder; halt(): JavaRailwaysServiceBuilder;
  storeAtDepot(depotId: string, options?: JavaRailwaysDepotStorageOptions): JavaRailwaysServiceBuilder;
  action(typeId: string, parameters: Readonly<Record<string, unknown>>): JavaRailwaysServiceBuilder;
  action(typeId: string, version: number, parameters: Readonly<Record<string, unknown>>): JavaRailwaysServiceBuilder;
  whenCondition(condition: JavaRailwaysCondition, then: (actions: JavaRailwaysRuntimeActions) => void, otherwise?: (actions: JavaRailwaysRuntimeActions) => void): JavaRailwaysServiceBuilder;
}
declare function main(timetable: JavaRailwaysTimetableBuilder): void;
