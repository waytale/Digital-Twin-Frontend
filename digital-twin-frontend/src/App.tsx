import DashboardPage from "./pages/DashboardPage";
import { LanguageProvider } from "./language/LanguageContext";

function App() {
  return (
      <LanguageProvider>
        <DashboardPage/>
      </LanguageProvider>
  );
}

export default App;