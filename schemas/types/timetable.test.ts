export {};

declare const timetable: JavaRailwaysTimetableBuilder;
const first = { id: 'head', group: 'FIRST', disposition: { type: 'DUTY', dutyId: 'source' } } as const;
const rest = { id: 'tail', group: 'REST', disposition: { type: 'HOLD' } } as const;
const partition = { from: 'HEAD', firstUnitCount: 1 } as const;

timetable
  .lineSpeedLimit('metro', 22)
  .operationalTrip('outbound', {
    defaults: { destination: 'Terminal', screens: [{ platform: 1 }, null] },
    segments: [{ serviceId: 'source', runId: 'main', unitSlots: [1] }],
  })
  .formationEvent('divide', { kind: 'SPLIT', coordinatorDutyId: 'source', partition, outputs: [rest, first] })
  .formationEvent('join', {
    kind: 'COUPLE', coordinatorDutyId: 'source', approachingDutyId: 'source', stationaryDutyId: 'branch',
    stationaryEnd: 'TAIL', rendezvous: { approachDestinationId: 'approach', stationaryDestinationId: 'standing' },
    maximumApproachSpeedMetersPerSecond: 0.5, output: { id: 'combined', disposition: { type: 'HOLD' } },
  });

// @ts-expect-error A split must have both a FIRST and a REST output.
timetable.formationEvent('duplicate', { kind: 'SPLIT', coordinatorDutyId: 'source', partition, outputs: [first, first] });
// @ts-expect-error Unassigned units are reserved for compiler-generated trips.
timetable.operationalTrip('automatic', { segments: [{ serviceId: 'source', runId: 'main', unitSlots: [], unassignedUnits: true }] });
// @ts-expect-error The speed limit is a numeric value in metres per second.
timetable.lineSpeedLimit('metro', '22');
