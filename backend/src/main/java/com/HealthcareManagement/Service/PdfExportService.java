package com.HealthcareManagement.Service;

import com.HealthcareManagement.Model.Appointment;
import com.HealthcareManagement.Model.Doctor;
import com.HealthcareManagement.Model.HealthReport;
import com.HealthcareManagement.Model.Medication;
import com.HealthcareManagement.Model.Patient;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class PdfExportService {

    private static final DeviceRgb BRAND_BLUE = new DeviceRgb(0, 97, 148);
    private static final DeviceRgb LIGHT_BG = new DeviceRgb(241, 245, 249);
    private static final DeviceRgb BORDER_GRAY = new DeviceRgb(203, 213, 225);

    public byte[] generateHealthReportPdf(HealthReport report) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(out);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf);
        document.setMargins(36, 36, 36, 36);

        Appointment appt = report.getAppointment();
        Patient patient = appt != null ? appt.getPatient() : null;
        Doctor doctor = appt != null ? appt.getDoctor() : null;

        addClinicHeader(document, "CLINICAL PRESCRIPTION & VISIT SUMMARY",
                "Encounter #APT-" + (appt != null ? appt.getId() : report.getId()));

        Table metaTable = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                .useAllAvailableWidth()
                .setMarginBottom(14);

        metaTable.addCell(infoCell("Patient Details",
                "Name: " + safe(patient != null ? patient.getName() : null) + "\n"
                        + "Patient ID: #" + (patient != null ? patient.getId() : "-") + "\n"
                        + "Age / Gender: " + safe(patient != null ? patient.getAge() : null) + " yrs / "
                        + safe(patient != null ? patient.getGender() : null) + "\n"
                        + "Blood Group: " + safe(patient != null ? patient.getBloodGroup() : null) + "\n"
                        + "Allergies: " + safe(patient != null ? patient.getAllergies() : "None reported")));

        String examDate = report.getExaminationDateTime() != null
                ? report.getExaminationDateTime().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
                : safe(appt != null ? appt.getAppointmentDate() : null);

        metaTable.addCell(infoCell("Consulting Physician",
                "Doctor: " + safe(doctor != null ? doctor.getName() : null) + "\n"
                        + "Department: " + safe(doctor != null ? doctor.getDepartment() : null) + "\n"
                        + "Speciality: " + safe(doctor != null ? doctor.getSpecialities() : null) + "\n"
                        + "Visit Date: " + safe(appt != null ? appt.getAppointmentDate() : null)
                        + " (" + safe(appt != null ? appt.getAppointmentTime() : null) + ")\n"
                        + "Examined At: " + examDate));

        document.add(metaTable);

        if (appt != null && (hasText(appt.getBloodPressure()) || hasText(appt.getTemperature())
                || hasText(appt.getPulseRate()) || hasText(appt.getSpo2()) || hasText(appt.getChiefComplaint()))) {
            Paragraph vitalsHeader = sectionHeading("Recorded Triage & Vitals");
            document.add(vitalsHeader);
            String vitalsLine = "BP: " + safe(appt.getBloodPressure())
                    + "   |   Temp: " + safe(appt.getTemperature())
                    + "   |   Pulse: " + safe(appt.getPulseRate())
                    + "   |   SpO2: " + safe(appt.getSpo2());
            document.add(new Paragraph(vitalsLine).setFontSize(10).setMarginBottom(4));
            if (hasText(appt.getChiefComplaint())) {
                document.add(new Paragraph("Chief Complaint: " + appt.getChiefComplaint())
                        .setFontSize(10).setMarginBottom(12));
            }
        }

        document.add(sectionHeading("Diagnosis & Clinical Assessment"));
        document.add(new Paragraph("Diagnosis: " + safe(report.getDisease()))
                .setBold().setFontSize(11).setMarginBottom(4));
        document.add(new Paragraph("Clinical Notes: " + safe(report.getNotes()))
                .setFontSize(10).setMarginBottom(14));

        document.add(sectionHeading("Electronic Prescription (Rx)"));
        Table rxTable = new Table(UnitValue.createPercentArray(new float[]{0.6f, 3f, 1.8f, 1.4f}))
                .useAllAvailableWidth()
                .setMarginBottom(18);

        rxTable.addHeaderCell(headerCell("#"));
        rxTable.addHeaderCell(headerCell("Medicine Name"));
        rxTable.addHeaderCell(headerCell("Dosage"));
        rxTable.addHeaderCell(headerCell("Schedule (M-A-N)"));

        List<Medication> prescriptions = report.getPrescriptions();
        if (prescriptions == null || prescriptions.isEmpty()) {
            Cell empty = new Cell(1, 4).add(new Paragraph("No medications prescribed"))
                    .setTextAlignment(TextAlignment.CENTER).setPadding(8);
            rxTable.addCell(empty);
        } else {
            int idx = 1;
            for (Medication med : prescriptions) {
                rxTable.addCell(bodyCell(String.valueOf(idx++)));
                rxTable.addCell(bodyCell(safe(med.getMedicineName())));
                rxTable.addCell(bodyCell(safe(med.getDosage())));
                rxTable.addCell(bodyCell(safe(med.getTiming())));
            }
        }
        document.add(rxTable);

        addFooter(document);
        document.close();
        return out.toByteArray();
    }

    public byte[] generateAppointmentReceiptPdf(Appointment appt) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(out);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf);
        document.setMargins(36, 36, 36, 36);

        Patient patient = appt.getPatient();
        Doctor doctor = appt.getDoctor();

        addClinicHeader(document, "CONSULTATION FEE RECEIPT", "Receipt #RCPT-" + appt.getId());

        Table details = new Table(UnitValue.createPercentArray(new float[]{1.5f, 2.5f}))
                .useAllAvailableWidth()
                .setMarginBottom(18);

        addKeyValueRow(details, "Appointment Reference", "#APT-" + appt.getId());
        addKeyValueRow(details, "Patient Name", safe(patient != null ? patient.getName() : null)
                + " (ID #" + (patient != null ? patient.getId() : "-") + ")");
        addKeyValueRow(details, "Contact", safe(patient != null ? patient.getContact() : null));
        addKeyValueRow(details, "Consulting Doctor", safe(doctor != null ? doctor.getName() : null));
        addKeyValueRow(details, "Department / Speciality", safe(doctor != null ? doctor.getDepartment() : null)
                + " / " + safe(doctor != null ? doctor.getSpecialities() : null));
        addKeyValueRow(details, "Appointment Date & Slot", safe(appt.getAppointmentDate()) + " | " + safe(appt.getAppointmentTime()));
        addKeyValueRow(details, "Payment Mode", safe(appt.getPaymentMode()));
        addKeyValueRow(details, "Consultation Charge", safe(appt.getConsultationCharge()));
        addKeyValueRow(details, "Appointment Status", formatArriveStatus(appt.getArrive()));

        document.add(details);
        addFooter(document);
        document.close();
        return out.toByteArray();
    }

    private void addClinicHeader(Document document, String subtitle, String refCode) {
        Table header = new Table(UnitValue.createPercentArray(new float[]{3, 1.5f}))
                .useAllAvailableWidth()
                .setMarginBottom(16);

        Cell left = new Cell()
                .add(new Paragraph("AegisHealth Clinical Network").setBold().setFontSize(18).setFontColor(BRAND_BLUE))
                .add(new Paragraph(subtitle).setFontSize(10).setFontColor(ColorConstants.DARK_GRAY))
                .setBorder(null)
                .setBorderBottom(new SolidBorder(BRAND_BLUE, 2))
                .setPaddingBottom(8);

        Cell right = new Cell()
                .add(new Paragraph(refCode).setBold().setFontSize(11).setTextAlignment(TextAlignment.RIGHT))
                .add(new Paragraph("City Central Hospital").setFontSize(9).setFontColor(ColorConstants.GRAY)
                        .setTextAlignment(TextAlignment.RIGHT))
                .setBorder(null)
                .setBorderBottom(new SolidBorder(BRAND_BLUE, 2))
                .setPaddingBottom(8);

        header.addCell(left);
        header.addCell(right);
        document.add(header);
    }

    private Paragraph sectionHeading(String title) {
        return new Paragraph(title)
                .setBold()
                .setFontSize(11)
                .setFontColor(BRAND_BLUE)
                .setMarginBottom(6);
    }

    private Cell infoCell(String title, String content) {
        return new Cell()
                .add(new Paragraph(title).setBold().setFontSize(10).setFontColor(BRAND_BLUE).setMarginBottom(4))
                .add(new Paragraph(content).setFontSize(9.5f))
                .setBackgroundColor(LIGHT_BG)
                .setBorder(new SolidBorder(BORDER_GRAY, 1))
                .setPadding(10);
    }

    private Cell headerCell(String text) {
        return new Cell()
                .add(new Paragraph(text).setBold().setFontSize(9.5f).setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(BRAND_BLUE)
                .setBorder(new SolidBorder(BRAND_BLUE, 1))
                .setPadding(6);
    }

    private Cell bodyCell(String text) {
        return new Cell()
                .add(new Paragraph(text).setFontSize(9.5f))
                .setBorder(new SolidBorder(BORDER_GRAY, 1))
                .setPadding(6);
    }

    private void addKeyValueRow(Table table, String key, String value) {
        table.addCell(new Cell()
                .add(new Paragraph(key).setBold().setFontSize(10))
                .setBackgroundColor(LIGHT_BG)
                .setBorder(new SolidBorder(BORDER_GRAY, 1))
                .setPadding(8));
        table.addCell(new Cell()
                .add(new Paragraph(value).setFontSize(10))
                .setBorder(new SolidBorder(BORDER_GRAY, 1))
                .setPadding(8));
    }

    private void addFooter(Document document) {
        document.add(new Paragraph("This is a system-generated clinical document from AegisHealth Clinical Portal.")
                .setFontSize(8.5f)
                .setFontColor(ColorConstants.GRAY)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(16));
    }

    private String formatArriveStatus(String arrive) {
        if ("1".equals(arrive)) return "Arrived / Completed";
        if ("-1".equals(arrive)) return "Cancelled";
        return "Scheduled / Pending";
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String safe(String value) {
        return hasText(value) ? value.trim() : "-";
    }
}
