export const CONTRACT_STATES = [
    { key: "toGenerate", statuses: ["AWAITING_CONTRACT"] },
    { key: "awaitingSignatures", statuses: ["AWAITING_SIGNATURES"] },
    { key: "signed", statuses: ["CONTRACT_SIGNED", "WORKING", "COMPLETED"] },
];

export const getContractStateKey = (status) =>
    CONTRACT_STATES.find(({ statuses }) => statuses.includes(status))?.key ?? null;

export const countByContractState = (candidatures) =>
    candidatures.reduce(
        (counts, { status }) => {
            const key = getContractStateKey(status);
            if (key) counts[key] += 1;
            return counts;
        },
        Object.fromEntries(CONTRACT_STATES.map(({ key }) => [key, 0]))
    );
