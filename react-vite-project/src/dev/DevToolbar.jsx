import { useState } from "react";
import fetcher from "@/utils/fetcher.js";
import { DEMO_ACCOUNTS } from "@/dev/devData.js";

const ACTIONS = [
    ["Lancer les rappels (8 h)", "/dev/run-reminders", "Rappels lancés"],
    ["Signer le contrat d'Alice (3 parties)", "/dev/sign-alice-contract"],
    ["Faire démarrer les stages", "/dev/start-internships"],
    ["Lucas + Sophie postulent (full-stack)", "/dev/apply-candidates"],
    ["Vider mes notifications", "/dev/clear-notifications", "Notifications lues"],
];

const DevToolbar = ({ onLogin }) => {
    const [status, setStatus] = useState(() => {
        const message = sessionStorage.getItem("devStatus") ?? "";
        sessionStorage.removeItem("devStatus");
        return message;
    });

    if (!import.meta.env.DEV) return null;

    const callDev = async (path, successMessage) => {
        setStatus("…");
        try {
            const response = await fetcher(path, { method: "POST" });
            if (!response.ok) return setStatus(`Erreur ${response.status}`);
            sessionStorage.setItem("devStatus", successMessage ?? await response.text());
            window.location.reload();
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
            {ACTIONS.map(([label, path, message]) => (
                <button key={path} type="button" onClick={() => callDev(path, message)} className="rounded border border-yellow-600 bg-white px-2 py-0.5 font-semibold text-yellow-900 hover:bg-yellow-100">
                    {label}
                </button>
            ))}
            {status && <span className="text-yellow-900">{status}</span>}
        </div>
    );
};

export default DevToolbar;
