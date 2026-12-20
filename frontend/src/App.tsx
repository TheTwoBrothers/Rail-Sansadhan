import { Link, Route, Routes } from "react-router-dom";
import Layout from "./components/Layout";
import JourneyDetail from "./pages/JourneyDetail";
import Journeys from "./pages/Journeys";
import PlanJourney from "./pages/PlanJourney";
import TrainStatus from "./pages/TrainStatus";

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<PlanJourney />} />
        <Route path="journeys" element={<Journeys />} />
        <Route path="journeys/:id" element={<JourneyDetail />} />
        <Route path="trains" element={<TrainStatus />} />
        <Route path="*" element={
          <div className="stack"><div className="lede"><h1>Page not found</h1></div>
            <Link className="btn btn-primary" to="/">Plan a journey</Link></div>
        } />
      </Route>
    </Routes>
  );
}
