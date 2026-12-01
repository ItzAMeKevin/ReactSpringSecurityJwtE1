import { describe, it, expect } from "vitest";
import getLocalizedNotification from "@/utils/getLocalizedNotification.js";

const makeT = (dictionary) => (key, options = {}) =>
    Object.entries(options).reduce(
        (value, [name, replacement]) => value.replaceAll(`{{${name}}}`, replacement ?? ""),
        dictionary[key] ?? key,
    );

describe("getLocalizedNotification", () => {
    it("should return the translated title and message when the event has a translation", () => {
        // Arrange
        const t = makeT({
            "notifications.types.JOB_OFFER_CREATED.title": "Offre de stage soumise",
            "notifications.types.JOB_OFFER_CREATED.message": "Votre offre est en attente de validation.",
        });
        const notification = { category: "JOB_OFFER", event: "JOB_OFFER_CREATED", message: null };

        // Act
        const result = getLocalizedNotification(notification, t);

        // Assert
        expect(result).toEqual({
            title: "Offre de stage soumise",
            message: "Votre offre est en attente de validation.",
        });
    });

    it("should fall back to the category when the event has no translation", () => {
        const t = makeT({ "notifications.categories.CV": "CV" });
        const notification = { category: "CV", event: "EVENEMENT_INCONNU", message: null };

        const result = getLocalizedNotification(notification, t);

        expect(result).toEqual({ title: "CV", message: "" });
    });

    it("should fall back when only the title is translated", () => {
        const t = makeT({
            "notifications.types.CV_ACCEPTED.title": "Votre CV a été accepté",
            "notifications.categories.CV": "CV",
        });
        const notification = { category: "CV", event: "CV_ACCEPTED", message: null };

        const result = getLocalizedNotification(notification, t);

        expect(result).toEqual({ title: "CV", message: "" });
    });

    it("should use the category and the raw message when there is no event", () => {
        const t = makeT({ "notifications.categories.CONTRACT": "Contrat" });
        const notification = { category: "CONTRACT", event: null, message: "Message brut" };

        const result = getLocalizedNotification(notification, t);

        expect(result).toEqual({ title: "Contrat", message: "Message brut" });
    });

    it("should show the job and employer for a new contract", () => {
        const t = makeT({
            "notifications.types.CONTRACT_CREATED.title": "Nouveau contrat de stage",
            "notifications.types.CONTRACT_CREATED.message": "Le contrat pour « {{title}} » chez {{company}} est prêt.",
        });
        const notification = {
            category: "CONTRACT",
            event: "CONTRACT_CREATED",
            params: ["Développeur", "Acme"],
            message: null,
        };

        expect(getLocalizedNotification(notification, t)).toEqual({
            title: "Nouveau contrat de stage",
            message: "Le contrat pour « Développeur » chez Acme est prêt.",
        });
    });

    it("should show a generic message for older contract notifications without details", () => {
        const t = makeT({
            "notifications.types.CONTRACT_CREATED.title": "Nouveau contrat de stage",
            "notifications.types.CONTRACT_CREATED.genericMessage": "Un nouveau contrat est prêt.",
        });

        expect(getLocalizedNotification({
            category: "CONTRACT",
            event: "CONTRACT_CREATED",
            params: [],
            message: null,
        }, t)).toEqual({
            title: "Nouveau contrat de stage",
            message: "Un nouveau contrat est prêt.",
        });
    });
});
