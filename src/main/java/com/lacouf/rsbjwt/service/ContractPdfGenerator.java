package com.lacouf.rsbjwt.service;

import org.apache.pdfbox.Loader;
import com.lacouf.rsbjwt.model.Adresse;
import com.lacouf.rsbjwt.model.Employer;
import com.lacouf.rsbjwt.model.JobOffer;
import com.lacouf.rsbjwt.model.Manager;
import com.lacouf.rsbjwt.model.Student;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

final class ContractPdfGenerator {
    private static final float PAGE_WIDTH = PDRectangle.LETTER.getWidth();
    private static final float PAGE_TOP_BASELINE = 750;
    private static final float MARGIN = 28;
    private static final float CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2;
    private static final float PAGE_BOTTOM_MARGIN = 50;
    private static final float RESPONSIBILITY_FONT_SIZE = 11;
    private static final float RESPONSIBILITY_LINE_HEIGHT = 14;
    private static final float RESPONSIBILITY_TITLE_GAP = 28;
    private static final float RESPONSIBILITY_GROUP_GAP = 8;
    private static final float BULLET_INDENT = 20;
    private static final List<ResponsibilityGroup> RESPONSIBILITIES = List.of(
            new ResponsibilityGroup("Le Collège s'engage à :", List.of(
                    "Assurer l'encadrement pédagogique du stagiaire par un superviseur de stage désigné.",
                    "Effectuer le suivi du stage auprès du stagiaire et du milieu de stage tout au long de la période prévue.",
                    "Évaluer les apprentissages du stagiaire en collaboration avec l'entreprise.",
                    "Agir comme intermédiaire si une difficulté survient entre le stagiaire et l'entreprise.")),
            new ResponsibilityGroup("L'entreprise s'engage à :", List.of(
                    "Confier au stagiaire des tâches liées à son programme d'études et décrites dans la présente entente.",
                    "Désigner un superviseur chargé d'accueillir, d'encadrer et de soutenir le stagiaire.",
                    "Offrir un milieu de travail sécuritaire, conforme aux lois et règlements en vigueur.",
                    "Verser la rémunération prévue et remplir l'évaluation du stagiaire demandée par le Collège.")),
            new ResponsibilityGroup("L'étudiant(e) s'engage à :", List.of(
                    "Respecter l'horaire de travail, les règles et les politiques internes de l'entreprise.",
                    "Accomplir avec professionnalisme les tâches qui lui sont confiées.",
                    "Préserver la confidentialité des informations obtenues dans le cadre du stage.",
                    "Aviser le Collège et l'entreprise de toute absence ou difficulté rencontrée.",
                    "Participer aux activités de suivi et d'évaluation prévues par le Collège.")));
    private static final float STUDENT_SIGNATURE_Y = 620;
    private static final float EMPLOYER_SIGNATURE_Y = 440;
    private static final float MANAGER_SIGNATURE_Y = 260;
    private static final PDFont REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDFont BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ContractPdfGenerator() {
    }

    static byte[] generate(JobOffer offer, Student student, Employer employer, Manager manager) throws IOException {
        String studentName = fullName(student.getFirstName(), student.getLastName(), "student");
        String employerName = required(employer.getCompanyName(), "employer");
        String managerName = fullName(manager.getFirstName(), manager.getLastName(), "manager");
        String jobTitle = required(offer.getTitle(), "job offer title");
        String description = required(offer.getDescription(), "job description");
        String salary = required(offer.getSalary(), "hourly salary");
        if (offer.getStartingDate() == null || offer.getDurationInWeeks() < 1) {
            throw new IllegalArgumentException("The job offer must have a start date and a positive duration");
        }
        String address = formatAddress(offer.getAdresse());
        String startDate = DATE_FORMAT.format(offer.getStartingDate());
        String endDate = DATE_FORMAT.format(offer.getStartingDate().plusWeeks(offer.getDurationInWeeks()));

        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            drawCover(document, studentName, jobTitle);
            drawTerms(document, managerName, employerName, studentName, address, startDate, endDate,
                    offer.getDurationInWeeks(), salary);
            drawDutiesAndResponsibilities(document, description);
            drawSignaturesPage(document, studentName, employerName, managerName);
            document.save(output);
            return output.toByteArray();
        }
    }

    static byte[] addStudentSignature(byte[] contractPdf, byte[] signatureBytes, LocalDate signedDate)
            throws IOException {
        return addSignature(contractPdf, signatureBytes, STUDENT_SIGNATURE_Y - 42, signedDate);
    }

    static byte[] addEmployerSignature(byte[] contractPdf, byte[] signatureBytes, LocalDate signedDate)
            throws IOException {
        return addSignature(contractPdf, signatureBytes, EMPLOYER_SIGNATURE_Y - 42, signedDate);
    }

    static byte[] addManagerSignature(byte[] contractPdf, byte[] signatureBytes, LocalDate signedDate)
            throws IOException {
        return addSignature(contractPdf, signatureBytes, MANAGER_SIGNATURE_Y - 42, signedDate);
    }

    private static byte[] addSignature(
            byte[] contractPdf, byte[] signatureBytes, float signatureBaseline, LocalDate signedDate)
            throws IOException {
        try (PDDocument document = Loader.loadPDF(contractPdf);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = document.getPage(document.getNumberOfPages() - 1);
            try (PDPageContentStream stream = new PDPageContentStream(
                    document, page, PDPageContentStream.AppendMode.APPEND, true)) {
                stream.setNonStrokingColor(Color.WHITE);
                stream.addRect(MARGIN - 4, signatureBaseline - 8, 220, 66);
                stream.addRect(MARGIN + 231, signatureBaseline + 8, 160, 16);
                stream.fill();
                PDImageXObject signature = PDImageXObject.createFromByteArray(
                        document, signatureBytes, "contract-signature");
                stream.drawImage(signature, MARGIN, signatureBaseline, 180, 54);
                text(stream, "Date : " + DATE_FORMAT.format(signedDate), REGULAR, 10,
                        MARGIN + 235, signatureBaseline + 12);
            }
            document.save(output);
            return output.toByteArray();
        }
    }

    private static void drawCover(PDDocument document, String studentName, String jobTitle) throws IOException {
        PDPage page = new PDPage(PDRectangle.LETTER);
        document.addPage(page);
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            centered(stream, "CONTRAT DE STAGE", BOLD, 26, 500);
            centered(stream, jobTitle, REGULAR, 16, 300);
            centered(stream, studentName, REGULAR, 14, 270);
        }
    }

    private static void drawTerms(
            PDDocument document,
            String managerName,
            String employerName,
            String studentName,
            String address,
            String startDate,
            String endDate,
            int durationInWeeks,
            String salary) throws IOException {
        PDPage page = new PDPage(PDRectangle.LETTER);
        document.addPage(page);
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            centered(stream, "ENTENTE DE STAGE INTERVENUE ENTRE LES PARTIES SUIVANTES", BOLD, 14, 750);
            centered(stream, "Dans le cadre de la formule ATE, les parties citées ci-dessous :", REGULAR, 12, 704);
            centered(stream, "Le gestionnaire de stage, " + managerName, REGULAR, 12, 678);
            centered(stream, "et", BOLD, 12, 644);
            centered(stream, "L'employeur, " + employerName, REGULAR, 12, 610);
            centered(stream, "et", BOLD, 12, 576);
            centered(stream, "L'étudiant(e), " + studentName, REGULAR, 12, 542);
            centered(stream, "Conviennent des conditions de stage suivantes :", REGULAR, 12, 500);

            float top = 470;
            top = drawSection(stream, "ENDROIT DU STAGE", List.of("Adresse : " + address), top);
            top = drawSection(stream, "DUREE DU STAGE", List.of(
                    "Date de début : " + startDate,
                    "Date de fin : " + endDate,
                    "Nombre total de semaines : " + durationInWeeks), top);
            drawSection(stream, "SALAIRE", List.of("Salaire horaire : " + formatHourlySalary(salary)), top);
        }
    }

    private static void drawDutiesAndResponsibilities(PDDocument document, String description) throws IOException {
        PDPage page = new PDPage(PDRectangle.LETTER);
        document.addPage(page);
        float currentBaselineY;
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            currentBaselineY = PAGE_TOP_BASELINE;
            centered(stream, "TACHES ET RESPONSABILITES DU STAGIAIRE", BOLD, 14, currentBaselineY);
            currentBaselineY = drawWrappedText(stream, description, REGULAR, 12, MARGIN,
                    currentBaselineY - 36, CONTENT_WIDTH, 16);
            currentBaselineY -= 18;
        }

        if (currentBaselineY - responsibilitiesHeight() < PAGE_BOTTOM_MARGIN) {
            page = new PDPage(PDRectangle.LETTER);
            document.addPage(page);
            currentBaselineY = PAGE_TOP_BASELINE;
        }
        try (PDPageContentStream stream = new PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true)) {
            drawResponsibilities(stream, currentBaselineY);
        }
    }

    private static void drawResponsibilities(PDPageContentStream stream, float currentBaselineY) throws IOException {
        centered(stream, "RESPONSABILITES", BOLD, 14, currentBaselineY);
        currentBaselineY -= RESPONSIBILITY_TITLE_GAP;
        for (ResponsibilityGroup group : RESPONSIBILITIES) {
            text(stream, group.heading(), BOLD, RESPONSIBILITY_FONT_SIZE, MARGIN, currentBaselineY);
            currentBaselineY -= RESPONSIBILITY_LINE_HEIGHT;
            for (String item : group.items()) {
                text(stream, "•", REGULAR, RESPONSIBILITY_FONT_SIZE, MARGIN + 8, currentBaselineY);
                currentBaselineY = drawWrappedText(stream, item, REGULAR, RESPONSIBILITY_FONT_SIZE,
                        MARGIN + BULLET_INDENT, currentBaselineY, CONTENT_WIDTH - BULLET_INDENT,
                        RESPONSIBILITY_LINE_HEIGHT);
            }
            currentBaselineY -= RESPONSIBILITY_GROUP_GAP;
        }
    }

    private static float responsibilitiesHeight() throws IOException {
        float height = RESPONSIBILITY_TITLE_GAP;
        for (ResponsibilityGroup group : RESPONSIBILITIES) {
            height += RESPONSIBILITY_LINE_HEIGHT + RESPONSIBILITY_GROUP_GAP;
            for (String item : group.items()) {
                height += wrap(item, REGULAR, RESPONSIBILITY_FONT_SIZE, CONTENT_WIDTH - BULLET_INDENT).size()
                        * RESPONSIBILITY_LINE_HEIGHT;
            }
        }
        return height;
    }

    private static void drawSignaturesPage(
            PDDocument document, String studentName, String employerName, String managerName) throws IOException {
        PDPage page = new PDPage(PDRectangle.LETTER);
        document.addPage(page);
        try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
            centered(stream, "SIGNATURES DU CONTRAT", BOLD, 18, 730);
            centered(stream, "Les parties s'engagent à respecter cette entente de stage.", REGULAR, 11, 700);
            drawSignatureBlock(stream, "L'étudiant(e)", studentName, STUDENT_SIGNATURE_Y);
            drawSignatureBlock(stream, "L'employeur", employerName, EMPLOYER_SIGNATURE_Y);
            drawSignatureBlock(stream, "Le gestionnaire de stage", managerName, MANAGER_SIGNATURE_Y);
        }
    }

    private static void drawSignatureBlock(
            PDPageContentStream stream, String role, String name, float baselineY) throws IOException {
        text(stream, role + " :", BOLD, 11, MARGIN, baselineY + 36);
        text(stream, name, REGULAR, 10, MARGIN, baselineY + 20);
        stream.moveTo(MARGIN, baselineY + 2);
        stream.lineTo(MARGIN + 210, baselineY + 2);
        stream.stroke();
        text(stream, "Date : __________________", REGULAR, 10, MARGIN + 235, baselineY - 30);
    }

    private static float drawSection(PDPageContentStream stream, String heading, List<String> lines, float top)
            throws IOException {
        float headingHeight = 24;
        float bodyHeight = Math.max(34, 18 * lines.size() + 10);
        float left = MARGIN;
        float width = CONTENT_WIDTH;

        stream.setNonStrokingColor(new Color(230, 230, 230));
        stream.addRect(left, top - headingHeight, width, headingHeight);
        stream.fill();
        stream.setStrokingColor(Color.BLACK);
        stream.addRect(left, top - headingHeight - bodyHeight, width, headingHeight + bodyHeight);
        stream.stroke();
        text(stream, heading, BOLD, 13, left + 8, top - 17);
        float lineBaselineY = top - headingHeight - 17;
        for (String line : lines) {
            text(stream, line, REGULAR, 12, left + 8, lineBaselineY);
            lineBaselineY -= 18;
        }
        return top - headingHeight - bodyHeight;
    }

    private static float drawWrappedText(
            PDPageContentStream stream,
            String value,
            PDFont font,
            float fontSize,
            float x,
            float firstBaselineY,
            float maxWidth,
            float lineHeight) throws IOException {
        float currentBaselineY = firstBaselineY;
        for (String line : wrap(value, font, fontSize, maxWidth)) {
            text(stream, line, font, fontSize, x, currentBaselineY);
            currentBaselineY -= lineHeight;
        }
        return currentBaselineY;
    }

    private static List<String> wrap(String value, PDFont font, float fontSize, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : value.trim().split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (font.getStringWidth(candidate) * fontSize / 1000 <= maxWidth || line.length() == 0) {
                line.setLength(0);
                line.append(candidate);
            } else {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    private static void centered(
            PDPageContentStream stream, String value, PDFont font, float size, float baselineY)
            throws IOException {
        float width = font.getStringWidth(value) * size / 1000;
        text(stream, value, font, size, Math.max(MARGIN, (PAGE_WIDTH - width) / 2), baselineY);
    }

    private static void text(
            PDPageContentStream stream, String value, PDFont font, float size, float x, float baselineY)
            throws IOException {
        stream.setNonStrokingColor(Color.BLACK);
        stream.beginText();
        stream.setFont(font, size);
        stream.newLineAtOffset(x, baselineY);
        stream.showText(value);
        stream.endText();
    }

    private static String formatAddress(Adresse address) {
        if (address == null) {
            throw new IllegalArgumentException("The job offer must have a workplace address");
        }
        String street = required(address.getNumeroCivic(), "civic number")
                + " " + required(address.getRue(), "street");
        String city = required(address.getVille(), "city")
                + " " + required(address.getCodePostal(), "postal code");
        String country = address.getPay();
        return street + ", " + city
                + (country == null || country.isBlank() ? "" : ", " + country.trim());
    }

    private static String formatHourlySalary(String salary) {
        return salary.matches("0+(\\.0+)?") ? "À discuter" : salary + " $/heure";
    }

    private static String fullName(String firstName, String lastName, String role) {
        return required(firstName, role + " first name") + " " + required(lastName, role + " last name");
    }

    private static String required(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing " + fieldName + " required to generate contract");
        }
        return value.trim();
    }

    private record ResponsibilityGroup(String heading, List<String> items) {
    }
}
