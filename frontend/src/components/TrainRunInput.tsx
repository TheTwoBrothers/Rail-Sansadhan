import type { TrainRunId } from "../api/types";

interface Props {
  legend: string;
  value: TrainRunId;
  onChange: (v: TrainRunId) => void;
  idPrefix: string;
}

export default function TrainRunInput({ legend, value, onChange, idPrefix }: Props) {
  return (
    <fieldset className="trainfield">
      <legend>{legend}</legend>
      <div className="field">
        <label htmlFor={`${idPrefix}-no`}>Train number</label>
        <input id={`${idPrefix}-no`} inputMode="numeric" autoComplete="off" maxLength={8} placeholder="12301"
          value={value.trainNumber}
          onChange={(e) => onChange({ ...value, trainNumber: e.target.value.replace(/[^0-9A-Za-z]/g, "") })} />
      </div>
      <div className="field">
        <label htmlFor={`${idPrefix}-date`}>Date it starts its run</label>
        <input id={`${idPrefix}-date`} type="date" value={value.originDate}
          onChange={(e) => onChange({ ...value, originDate: e.target.value })} />
      </div>
    </fieldset>
  );
}
