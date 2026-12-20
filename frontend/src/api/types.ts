// Mirrors the Java records in the Spring Boot project.
// Instants arrive as ISO-8601 strings, LocalDate as "YYYY-MM-DD",
// Duration as an ISO-8601 string ("PT35M") or a number of seconds.

export type Iso = string;
export type DurationValue = string | number | null;

export type TrainRunningStatus =
  | "NOT_STARTED" | "RUNNING" | "COMPLETED" | "CANCELLED" | "DIVERTED" | "UNKNOWN";
export type DataConfidence = "LOW" | "MEDIUM" | "HIGH" | "UNKNOWN";
export type StopType = "HALT" | "PASSING" | "ORIGIN" | "DESTINATION" | "UNKNOWN";
export type TimingBasis = "REPORTED" | "PREDICTED" | "ESTIMATED" | "UNKNOWN";
export type JourneyStatus = "CREATED" | "MONITORING" | "COMPLETED" | "CANCELLED" | "EXPIRED";
export type RiskLevel = "SAFE" | "AT_RISK" | "CRITICAL" | "UNKNOWN";

export interface TrainRunId {
  trainNumber: string;
  originDate: string;
}

export interface TrainStop {
  stationCode: string;
  stationName: string | null;
  sequence: number;
  scheduledArrival: Iso | null;
  scheduledDeparture: Iso | null;
  estimatedArrival: Iso | null;
  estimatedDeparture: Iso | null;
  actualArrival: Iso | null;
  actualDeparture: Iso | null;
  lastReportedAt: Iso | null;
  arrivalDelayMinutes: number | null;
  departureDelayMinutes: number | null;
  platformNumber: string | null;
  haltMinutes: number | null;
  distanceKm: number | null;
  stopping: boolean;
  hasArrived: boolean;
  hasDeparted: boolean;
  diverted: boolean;
  stopType: StopType | null;
  timingBasis: TimingBasis | null;
}

export interface DataFreshness {
  lastReportedAt: Iso | null;
  retrievedAt: Iso | null;
  fetchedAt: Iso | null;
}

export interface TrainRunSnapshot {
  runId: TrainRunId;
  trainName: string | null;
  trainType: string | null;
  sourceStationCode: string | null;
  destinationStationCode: string | null;
  currentStationCode: string | null;
  nextStationCode: string | null;
  status: TrainRunningStatus;
  fullyCancelled: boolean;
  currentDelayMinutes: number | null;
  confidence: DataConfidence;
  distanceCoveredKm: number | null;
  totalDistanceKm: number | null;
  freshness: DataFreshness;
  stops: TrainStop[];
}

export interface ConnectionDiscoveryRequest {
  firstTrain: TrainRunId;
  secondTrain: TrainRunId;
}

export interface ConnectionCandidate {
  stationCode: string;
  stationName: string | null;
  firstTrainStop: TrainStop | null;
  secondTrainStop: TrainStop | null;
  scheduledTransferWindow: DurationValue;
  estimatedTransferWindow: DurationValue;
}

export interface ConnectionDiscoveryResponse {
  firstTrain: TrainRunId;
  secondTrain: TrainRunId;
  candidates: ConnectionCandidate[];
}

export interface JourneyRegistrationRequest {
  firstTrain: TrainRunId;
  secondTrain: TrainRunId;
  boardingStationCode: string;
  interchangeStationCode: string;
  destinationStationCode: string;
}

export interface JourneyLeg {
  id: string;
  sequence: number;
  runId: TrainRunId;
  boardingStationCode: string;
  destinationStationCode: string;
  scheduledBoardingTime: Iso;
  scheduledArrivalTime: Iso;
}

export interface JourneyConnection {
  id: string;
  arrivingLegId: string;
  departingLegId: string;
  stationCode: string;
  scheduledArrival: Iso;
  scheduledDeparture: Iso;
  minimumTransferTime: DurationValue;
}

export interface Journey {
  id: string;
  monitoringGroupId: string | null;
  legs: JourneyLeg[];
  connections: JourneyConnection[];
  status: JourneyStatus;
  createdAt: Iso;
  updatedAt: Iso;
}

// Latest server-side assessment (optional read endpoint).
export interface ConnectionAssessment {
  monitoringGroupId: string;
  expectedArrival: Iso | null;
  expectedDeparture: Iso | null;
  requiredTransferTime: DurationValue;
  riskLevel: RiskLevel;
  missProbability: number | null;
  predictedSlackMinutes: number | null;
  predictionConfidence: DataConfidence | null;
  assessedAt: Iso;
}

export interface ClassAvailability {
  classCode: string;
  status: string;
  fare: number | null;
}
export interface TrainRouteOption {
  trainNumber: string;
  trainName: string;
  trainType: string | null;
  fromStationCode: string;
  toStationCode: string;
  scheduledDeparture: Iso;
  scheduledArrival: Iso;
  durationMinutes: number;
  classes: string[];
  availability: ClassAvailability[];
}
