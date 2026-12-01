import { btnAccept, btnRefuse, dangerCard, successCard } from "@/styles/classes.js";

export const OPEN_APPLICATION_STATUSES = ["PENDING", "PENDING_INTERVIEW", "INTERVIEW_SCHEDULED", "INTERVIEW_COMPLETED"];

export const CANDIDATE_ACTIONS = {
    hire: {
        endpoint: "hire",
        nextStatus: "HIRE_PENDING",
        labelKey: "employeurCandidats.embaucher",
        confirmKey: "employeurCandidats.confirmation.embaucher",
        button: btnAccept,
        panel: successCard,
    },
    reject: {
        endpoint: "reject",
        nextStatus: "DECLINED",
        labelKey: "employeurCandidats.nePasRetenir",
        confirmKey: "employeurCandidats.confirmation.nePasRetenir",
        button: btnRefuse,
        panel: dangerCard,
    },
};
