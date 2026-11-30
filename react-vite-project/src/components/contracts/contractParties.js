export const CONTRACT_PARTIES = {
    student: {
        hasSigned: (contract) => contract.signedByStudent,
        counterpart: (contract) => contract.employerName,
    },
    employer: {
        hasSigned: (contract) => contract.signedByEmployer,
        counterpart: (contract) => [contract.studentFirstName, contract.studentLastName].filter(Boolean).join(" "),
    },
};
