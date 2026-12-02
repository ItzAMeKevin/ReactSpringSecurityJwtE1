import { useState } from "react";
import fetcher from "@/utils/fetcher.js";
import { DEMO_ACCOUNTS } from "@/dev/devData.js";

const DevToolbar = ({ onLogin }) => {
    const [status, setStatus] = useState("");

    if (!import.meta.env.DEV) return null;

    const runReminders = async () => {
        setStatus("…");
        try {
            const response = await fetcher("/dev/run-reminders", { method: "POST" });
            setStatus(response.ok ? "Rappels lancés" : `Erreur ${response.status}`);
        } catch {
            setStatus("Erreur réseau");
        }
    };

    const applyCandidates = async () => {
        setStatus("…");
        try {
            const response = await fetcher("/dev/apply-candidates", { method: "POST" });
            setStatus(response.ok ? `Ont postulé : ${await response.text()}` : `Erreur ${response.status}`);
        } catch {
            setStatus("Erreur réseau");
        }
    };

    const handleAccount = (event) => {
        const account = DEMO_ACCOUNTS[event.target.value];
        if (account) onLogin(account[1], account[2]);
        event.target.value = "";
    };

    return (
        <div className="fixed bottom-2 right-2 z-[2000] flex flex-wrap items-center gap-2 rounded border border-dashed border-yellow-500 bg-yellow-50 px-2 py-1 text-xs shadow">
            <span className="font-bold text-yellow-800">DEV</span>
            <select defaultValue="" onChange={handleAccount} className="rounded border border-yellow-600 bg-white px-1 py-0.5">
                <option value="" disabled>Se connecter en…</option>
                {DEMO_ACCOUNTS.map(([label], index) => (
                    <option key={label} value={index}>{label}</option>
                ))}
            </select>
            <button type="button" onClick={runReminders} className="rounded border border-yellow-600 bg-white px-2 py-0.5 font-semibold text-yellow-900 hover:bg-yellow-100">
                Lancer les rappels (8 h)
            </button>
            <button type="button" onClick={applyCandidates} className="rounded border border-yellow-600 bg-white px-2 py-0.5 font-semibold text-yellow-900 hover:bg-yellow-100">
                Lucas + Sophie postulent (full-stack)
            </button>
            {status && <span className="text-yellow-900">{status}</span>}
        </div>
    );
};

export default DevToolbar;
