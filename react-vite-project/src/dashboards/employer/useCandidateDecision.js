import { useState } from "react";
import sendPut from "@/utils/sendPut.js";
import { CANDIDATE_ACTIONS } from "@/dashboards/employer/candidateDecisionActions.js";

const useCandidateDecision = ({ offerId, cvId, onDecided }) => {
    const [action, setAction] = useState(null);
    const [isProcessing, setIsProcessing] = useState(false);
    const [errorKey, setErrorKey] = useState(null);

    const openAction = (kind) => {
        setErrorKey(null);
        setAction(kind);
    };

    const cancel = () => setAction(null);

    const confirm = async () => {
        const { endpoint, nextStatus } = CANDIDATE_ACTIONS[action];
        setIsProcessing(true);
        setErrorKey(null);
        try {
            await sendPut(`/employer/${offerId}/candidates/${cvId}/${endpoint}`);
            onDecided(action, nextStatus);
            setAction(null);
        } catch (error) {
            setErrorKey(error.message);
        } finally {
            setIsProcessing(false);
        }
    };

    return {
        action,
        current: action && CANDIDATE_ACTIONS[action],
        isProcessing,
        errorKey,
        openAction,
        cancel,
        confirm,
    };
};

export default useCandidateDecision;
