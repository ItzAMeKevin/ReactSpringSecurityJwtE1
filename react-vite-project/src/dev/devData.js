import { INTERN_EVALUATION_SECTIONS } from "@/config/internEvaluationCriteria.js";

// ── Demo accounts (label, email, password) ──────────────────────────────────
export const DEMO_ACCOUNTS = [
    ["Étudiante Léa (inscrite à l'acte 1)", "lea.martin@etudiant.ca", "Demo1234"],
    ["Employeur Acme (inscrit à l'acte 1)", "zoe@acme.com", "Demo1234"],
    ["GS Marc (inscrit à l'acte 1)", "marc.dubois@cegep-demo.ca", "Demo1234"],
    ["GS informatique : Marie", "marie.leclerc@cegep-demo.ca", "Marie1234"],
    ["GS génie civil : Nadia", "nadia.cote@cegep-demo.ca", "Nadia1234"],
    ["GS hôtellerie : Olivier", "olivier.bergeron@cegep-demo.ca", "Olivier1234"],
    ["GS logistique : Camille", "camille.dufour@cegep-demo.ca", "Camille1234"],
    ["Employeur Nexus", "stages@nexustech.ca", "Nexus1234"],
    ["Employeur CMR", "stages@cmr.ca", "Cmrc1234"],
    ["Étudiante Sophie", "sophie.tremblay@etudiant.ca", "Sophie1234"],
    ["Étudiant Lucas", "lucas.gagnon@etudiant.ca", "Lucas1234"],
    ["Étudiante Alice", "alice.bouchard@etudiant.ca", "Alice1234"],
    ["Étudiant Jaime", "jaime.laguerre@etudiant.ca", "Jaime1234"],
    ["Étudiant Maxime", "maxime.pelletier@etudiant.ca", "Maxime1234"],
    ["Étudiante Mika", "mika.amara@etudiant.ca", "Mika1234"],
    ["Étudiante Émilie", "emilie.fortier@etudiant.ca", "Emilie1234"],
    ["Étudiant Théo", "theo.girard@etudiant.ca", "Theo1234"],
];

const daysFromNow = (days) => {
    const date = new Date();
    date.setDate(date.getDate() + days);
    return date.toISOString().split("T")[0];
};

// ── Registration ────────────────────────────────────────────────────────────
const PASSWORD = "Demo1234";
const IDENTITY = {
    student: { nom: "Martin", prenom: "Léa", courriel: "lea.martin@etudiant.ca" },
    employer: { nom: "Girard", prenom: "Zoé", courriel: "zoe@acme.com" },
    manager: { nom: "Dubois", prenom: "Marc", courriel: "marc.dubois@cegep-demo.ca" },
};
const ROLE_FIELDS = {
    student: { matricule: "2450001", programme: "TECHNIQUES_INFORMATIQUE" },
    manager: { matricule: "2450002", programme: "TECHNIQUES_INFORMATIQUE" },
    employer: {
        nomEntreprise: "Acme inc.", adresse: "100 rue Sainte-Catherine", codePostal: "H2X1Y5",
        ville: "Montréal", telephone: "5145550100", identifiant: "1234567890",
    },
};

export const registrationValues = (role) => ({
    ...IDENTITY[role], motDePasse: PASSWORD, confirmation: PASSWORD, ...ROLE_FIELDS[role],
});

export const registrationErrorCases = (role) => {
    const base = registrationValues(role);
    const cases = [
        ["Courriel invalide", { courriel: "lea.martin@etudiant" }],
        ["Mot de passe faible", { motDePasse: "abc", confirmation: "abc" }],
        ["Confirmation différente", { confirmation: "Autre1234" }],
        ["Courriel déjà pris", { courriel: "sophie.tremblay@etudiant.ca" }],
    ];
    if (role !== "employer") cases.push(["Matricule invalide", { matricule: "245000" }]);
    if (role === "employer") cases.push(["Code postal invalide", { codePostal: "H2X 1Y" }]);
    return cases.map(([label, override]) => ({ label, values: { ...base, ...override } }));
};

// ── Job offer ───────────────────────────────────────────────────────────────
export const offerValues = {
    title: "Développeur mobile", description: "Développement d'une application mobile pour nos clients.",
    requirements: "Java ou Kotlin, Git", salary: "22", startingDate: "2027-02-01", durationInWeeks: "15",
    numberOfPositions: "1", programe: "TECHNIQUES_INFORMATIQUE", street: "rue Sainte-Catherine",
    civicNumber: "100", city: "Montréal", country: "Canada", postalCode: "H2X1Y5",
};
export const offerErrorValues = { ...offerValues, salary: "vingt", postalCode: "123", startingDate: "2020-01-01" };

// ── Interview ───────────────────────────────────────────────────────────────
export const interviewValues = () => ({
    interviewType: "ONLINE",
    videoLink: "https://meet.example.com/entrevue",
    address: { pays: "Canada", ville: "", rue: "", numeroCivic: "", codePostal: "" },
    notes: "Merci de confirmer l'un des créneaux proposés.",
    slots: [
        { id: 1, date: daysFromNow(3), startTime: "10:00", endTime: "11:00" },
        { id: 2, date: daysFromNow(4), startTime: "14:00", endTime: "15:00" },
    ],
});

// ── Evaluation of the intern (employer) ─────────────────────────────────────
export const internEvaluationValues = (complete = true) => {
    const keys = INTERN_EVALUATION_SECTIONS.flatMap(({ key, criteria }) => criteria.map((c) => `${key}.${c}`));
    const ratings = Object.fromEntries(keys.map((key) => [key, "TA"]));
    ratings["productivity.pace"] = "PA";
    ratings["skills.initiative"] = "PA";
    return complete
        ? {
            ratings, globalAppraisal: "meets", appraisalDetails: "Très bon stagiaire, autonome.",
            discussedWithIntern: "oui", supervisionHoursPerWeek: "5", welcomeAgain: "oui",
            comments: "Nous l'accueillerions volontiers à nouveau.", evaluatorName: "Jean Dupuis",
            evaluatorRole: "Superviseur de stage", signature: "Jean Dupuis",
        }
        : { ratings: Object.fromEntries(keys.slice(0, 5).map((key) => [key, "TA"])), evaluatorName: "Jean Dupuis" };
};

// ── Evaluation of the internship site (GS) ──────────────────────────────────
export const siteEvaluationValues = (complete = true) => complete
    ? {
        stageNumero: "1", taches: "TA", accueil: "TA", encadrement: "TA", heuresMois1: "5", heuresMois2: "5",
        heuresMois3: "4", salaire: "TA", salaireParHeure: "22", communication: "TA", equipement: "TA",
        volume: "PA", hygiene: "TA", climat: "TA", transport: "PA",
        commentaires: "Milieu accueillant, encadrement régulier.", stagePrivilegie: "1", nbStagiaires: "2",
        memeStagiaire: "oui", quartsVariables: "non", signature: "Enseignant responsable",
    }
    : { taches: "TA", accueil: "TA" };

// ── Refusal comments ────────────────────────────────────────────────────────
export const refusalComment = "Informations trop sommaires : merci de préciser les tâches et l'horaire.";
