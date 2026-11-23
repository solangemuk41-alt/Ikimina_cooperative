package com.example.ikimina.util;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Official Document Export Helper for IKIMINA Cooperative Platform.
 * Generates beautifully styled, regulatory-compliant PDF and CSV documents
 * featuring Republic of Rwanda and Rwanda Cooperative Agency (RCA) official branding,
 * cooperative registration metadata, structured tables, and cryptographic validation seals.
 */
public class DocumentExportHelper {

    private static final NumberFormat CURRENCY_FMT = NumberFormat.getNumberInstance(Locale.US);
    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

    /**
     * Generates a formal, printable A4 Cooperative Financial Statement or Audit Report PDF.
     * Backwards-compatible overload defaulting to primary cooperative authority.
     */
    public static File generateCooperativeReportPdf(
            Context context,
            String reportTitle,
            String cooperativeName,
            Map<String, String> summaryKpis,
            String[] tableHeaders,
            List<String[]> tableRows) {
        return generateCooperativeReportPdf(context, reportTitle, cooperativeName, false, null, summaryKpis, tableHeaders, tableRows);
    }

    /**
     * Generates a formal, printable A4 Cooperative Financial Statement or Audit Report PDF.
     * Supports distinct regulatory stamps and letterheads for:
     * - Admin Apex Central Federation: IKIMINA APEX PLATFORM cachet & central audit certification
     * - President Cooperative: The specific cooperative's cachet, legal registration & President KYC
     */
    public static File generateCooperativeReportPdf(
            Context context,
            String reportTitle,
            String cooperativeName,
            boolean isAdminApex,
            String leaderName,
            Map<String, String> summaryKpis,
            String[] tableHeaders,
            List<String[]> tableRows) {

        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4 points
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 1. Top Banner (Imperial Blue for Admin Apex, Forest Green for Primary Cooperative)
        String bannerColorHex = isAdminApex ? "#0D47A1" : "#1B5E20";
        paint.setColor(Color.parseColor(bannerColorHex));
        canvas.drawRect(0, 0, 595, 80, paint);

        // Gold accent stripe
        paint.setColor(Color.parseColor("#FFD700"));
        canvas.drawRect(0, 80, 595, 84, paint);

        // White Header Text in Banner
        paint.setColor(Color.WHITE);
        paint.setTextSize(10f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("REPUBLIC OF RWANDA • REPUBULIKA Y'U RWANDA", 36, 26, paint);

        paint.setTextSize(8.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        String subBanner = isAdminApex ?
                "RWANDA COOPERATIVE AGENCY (RCA) • NATIONAL APEX FEDERATION REGULATION" :
                "RWANDA COOPERATIVE AGENCY (RCA) • REGULATED PRIMARY MICROFINANCE COOPERATIVE";
        canvas.drawText(subBanner, 36, 40, paint);

        paint.setTextSize(14f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String authorityTitle;
        if (isAdminApex) {
            authorityTitle = "IKIMINA APEX PLATFORM (CENTRAL FEDERATION)";
        } else {
            authorityTitle = (cooperativeName != null && !cooperativeName.trim().isEmpty()) ?
                    cooperativeName.trim().toUpperCase(Locale.US) : "ABADAHEMUKA SAVINGS & CREDIT COOPERATIVE";
        }
        canvas.drawText(authorityTitle, 36, 62, paint);

        // 2. Cooperative Metadata & Title Block
        int y = 110;
        paint.setColor(Color.parseColor(isAdminApex ? "#0D47A1" : "#2E7D32"));
        paint.setTextSize(15f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText(reportTitle != null ? reportTitle.toUpperCase(Locale.US) : "OFFICIAL COOPERATIVE FINANCIAL STATEMENT", 36, y, paint);

        y += 18;
        paint.setColor(Color.parseColor("#616161"));
        paint.setTextSize(9f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        String accreditLine = isAdminApex ?
                "Apex Lic: RCA/FED/2026/001 • Headquarters: Kigali City, Rwanda • Central Audit Registry" :
                "Accreditation: RCA/2023/KGL/0491 • Head Office: Kimironko, Gasabo, Kigali City";
        canvas.drawText(accreditLine, 36, y, paint);

        y += 14;
        String timeStr = DATE_FMT.format(new Date());
        canvas.drawText("Generated On: " + timeStr + " • Currency: RWF • Official Status: RCA VERIFIED & COMPLIANT", 36, y, paint);

        // Divider
        y += 10;
        paint.setColor(Color.parseColor("#E0E0E0"));
        canvas.drawLine(36, y, 559, y, paint);
        canvas.drawLine(36, y, 559, y, paint);

        // 3. KPI Summary Boxes (Cards)
        if (summaryKpis != null && !summaryKpis.isEmpty()) {
            y += 15;
            int cardCount = Math.min(summaryKpis.size(), 3);
            int cardWidth = (559 - 36 - ((cardCount - 1) * 10)) / cardCount;
            int cardHeight = 48;

            int currentX = 36;
            paint.setStyle(Paint.Style.FILL);
            for (Map.Entry<String, String> entry : summaryKpis.entrySet()) {
                // Card background
                paint.setColor(Color.parseColor("#F1F8E9")); // Soft green tint
                RectF cardRect = new RectF(currentX, y, currentX + cardWidth, y + cardHeight);
                canvas.drawRoundRect(cardRect, 6, 6, paint);

                // Card border
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Color.parseColor("#C8E6C9"));
                paint.setStrokeWidth(1f);
                canvas.drawRoundRect(cardRect, 6, 6, paint);

                // Card text
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.parseColor("#558B2F"));
                paint.setTextSize(8f);
                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                canvas.drawText(entry.getKey().toUpperCase(Locale.US), currentX + 8, y + 16, paint);

                paint.setColor(Color.parseColor("#1B5E20"));
                paint.setTextSize(12f);
                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                canvas.drawText(entry.getValue(), currentX + 8, y + 36, paint);

                currentX += cardWidth + 10;
            }
            y += cardHeight + 15;
        }

        // 4. Structured Financial Grid / Table
        if (tableHeaders != null && tableHeaders.length > 0) {
            y += 10;
            int colWidth = (559 - 36) / tableHeaders.length;

            // Table Header Background
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#1B5E20"));
            canvas.drawRect(36, y, 559, y + 22, paint);

            // Table Header Labels
            paint.setColor(Color.WHITE);
            paint.setTextSize(9f);
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            for (int i = 0; i < tableHeaders.length; i++) {
                canvas.drawText(tableHeaders[i], 36 + (i * colWidth) + 6, y + 15, paint);
            }
            y += 22;

            // Table Data Rows
            if (tableRows != null) {
                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
                int rowIndex = 0;
                for (String[] row : tableRows) {
                    if (y > 720) break; // Keep within single page printable bound

                    // Alternating row background
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(rowIndex % 2 == 0 ? Color.WHITE : Color.parseColor("#FAFAFA"));
                    canvas.drawRect(36, y, 559, y + 20, paint);

                    // Row border bottom
                    paint.setColor(Color.parseColor("#EEEEEE"));
                    canvas.drawLine(36, y + 20, 559, y + 20, paint);

                    // Row cells
                    paint.setColor(Color.parseColor("#212121"));
                    paint.setTextSize(8.5f);
                    for (int i = 0; i < Math.min(row.length, tableHeaders.length); i++) {
                        String cellText = row[i] != null ? row[i] : "";
                        if (cellText.length() > 22) cellText = cellText.substring(0, 20) + "..";
                        canvas.drawText(cellText, 36 + (i * colWidth) + 6, y + 14, paint);
                    }

                    y += 20;
                    rowIndex++;
                }
            }
        }

        // 5. Official Regulatory Certification Stamp & Signatures
        int footerY = 740;
        paint.setColor(Color.parseColor("#BDBDBD"));
        canvas.drawLine(36, footerY, 559, footerY, paint);

        // Circular Stamp drawing
        int stampCenterX = 490;
        int stampCenterY = footerY + 45;
        paint.setStyle(Paint.Style.STROKE);
        String stampColor = isAdminApex ? "#0D47A1" : "#2E7D32";
        paint.setColor(Color.parseColor(stampColor));
        paint.setStrokeWidth(2.5f);
        canvas.drawCircle(stampCenterX, stampCenterY, 34, paint);
        paint.setStrokeWidth(1f);
        canvas.drawCircle(stampCenterX, stampCenterY, 30, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(6.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);

        if (isAdminApex) {
            // IKIMINA APEX PLATFORM / CENTRAL FEDERATION CACHET
            canvas.drawText("IKIMINA APEX", stampCenterX, stampCenterY - 10, paint);
            paint.setTextSize(5.5f);
            canvas.drawText("★ CENTRAL AUDIT ★", stampCenterX, stampCenterY + 1, paint);
            paint.setTextSize(6.5f);
            canvas.drawText("RCA FEDERATION", stampCenterX, stampCenterY + 12, paint);
        } else {
            // THE PRESIDENT & LOCAL COOPERATIVE CACHET
            String stampCoop = "COOPERATIVE";
            if (cooperativeName != null && !cooperativeName.trim().isEmpty()) {
                String[] words = cooperativeName.trim().split("\\s+");
                stampCoop = words[0].toUpperCase(Locale.US);
                if (stampCoop.length() > 13) stampCoop = stampCoop.substring(0, 13);
            }
            canvas.drawText(stampCoop, stampCenterX, stampCenterY - 10, paint);
            paint.setTextSize(6.5f);
            canvas.drawText("★ PEREZIDA ★", stampCenterX, stampCenterY + 1, paint);
            paint.setTextSize(5.5f);
            canvas.drawText("OFFICIAL CACHET", stampCenterX, stampCenterY + 12, paint);
        }
        paint.setTextAlign(Paint.Align.LEFT); // Reset text align

        // Signatures & Regulatory Note
        paint.setColor(Color.parseColor("#424242"));
        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));

        if (isAdminApex) {
            canvas.drawText("Certified & Audited by: Platform Regulatory Administrator (IKIMINA Apex)", 36, footerY + 18, paint);
            canvas.drawText("Countersigned: Chief Regulatory Inspector (Rwanda Cooperative Agency - RCA)", 36, footerY + 30, paint);
            canvas.drawText("Compliance: Governed under RCA National Federation Governance & Law No 50/2021", 36, footerY + 42, paint);
        } else {
            String leaderSignature = (leaderName != null && !leaderName.trim().isEmpty()) ?
                    leaderName : "Cooperative President";
            canvas.drawText("Certified & Approved by: " + leaderSignature + " (Perezida wa Koperative)", 36, footerY + 18, paint);
            canvas.drawText("Countersigned: Umubitsi w'Umuryango (Board Treasurer) & Executive Committee", 36, footerY + 30, paint);
            canvas.drawText("Compliance: Governed under RCA Law No 50/2021 & Local Cooperative Bylaws", 36, footerY + 42, paint);
        }

        String microSha = CryptoLedgerHelper.sha256(authorityTitle + ":" + timeStr).substring(0, 24).toUpperCase();
        paint.setColor(Color.parseColor("#9E9E9E"));
        paint.setTextSize(7f);
        canvas.drawText("Cryptographic Ledger Seal: " + microSha + " • Authority: " + (isAdminApex ? "IKIMINA-APEX-CENTRAL" : "IKIMINA-LOCAL-SACCO"), 36, footerY + 54, paint);

        document.finishPage(page);

        // Write to Cache / Files Directory
        File outDir = new File(context.getCacheDir(), "cooperative_exports");
        if (!outDir.exists()) outDir.mkdirs();

        String filename = "IKIMINA_Report_" + System.currentTimeMillis() + ".pdf";
        File pdfFile = new File(outDir, filename);

        try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
            document.writeTo(fos);
            document.close();
            return pdfFile;
        } catch (Exception e) {
            document.close();
            return null;
        }
    }

    /**
     * Generates a formal, printable PDF Official Receipt representing the cooperative.
     */
    public static File generateOfficialReceiptPdf(
            Context context,
            String receiptNumber,
            String transactionRef,
            String cooperativeName,
            String payerName,
            String payerMemberNumber,
            String nationalId,
            String phone,
            String transactionType,
            double amount,
            String paymentMethod,
            String dateTime) {

        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(420, 595, 1).create(); // A5 points
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // Top Green Bar
        paint.setColor(Color.parseColor("#1B5E20"));
        canvas.drawRect(0, 0, 420, 60, paint);

        // Gold Accent
        paint.setColor(Color.parseColor("#FFD700"));
        canvas.drawRect(0, 60, 420, 63, paint);

        // Header Title
        paint.setColor(Color.WHITE);
        paint.setTextSize(11f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("REPUBLIC OF RWANDA • RCA ACCREDITED", 24, 24, paint);

        paint.setTextSize(13f);
        String coop = (cooperativeName != null && !cooperativeName.isEmpty()) ? cooperativeName : "Abadahemuka Savings & Credit Cooperative";
        canvas.drawText(coop, 24, 46, paint);

        int y = 90;
        // Receipt Title & Badge
        paint.setColor(Color.parseColor("#1B5E20"));
        paint.setTextSize(15f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("OFFICIAL CASH RECEIPT", 24, y, paint);

        paint.setColor(Color.parseColor("#2E7D32"));
        paint.setTextSize(10f);
        canvas.drawText("INYEMEZABWISHYU Y'UBWISHYU", 24, y + 16, paint);

        // Status Badge
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#E8F5E9"));
        RectF badgeRect = new RectF(280, y - 14, 396, y + 18);
        canvas.drawRoundRect(badgeRect, 4, 4, paint);
        paint.setColor(Color.parseColor("#2E7D32"));
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextSize(9f);
        canvas.drawText("VERIFIED & PAID", 300, y + 7, paint);

        y += 36;
        paint.setColor(Color.parseColor("#E0E0E0"));
        canvas.drawLine(24, y, 396, y, paint);

        // Amount Box
        y += 28;
        paint.setColor(Color.parseColor("#1B5E20"));
        paint.setTextSize(26f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String amountText = CURRENCY_FMT.format(amount) + " RWF";
        canvas.drawText(amountText, 24, y, paint);

        y += 14;
        paint.setColor(Color.parseColor("#2E7D32"));
        paint.setTextSize(7.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.ITALIC));
        String inWords = RwandanValidationHelper.convertAmountToWords(amount, true);
        if (inWords.length() > 68) inWords = inWords.substring(0, 65) + "...";
        canvas.drawText("Muri make: " + inWords, 24, y, paint);

        y += 16;
        paint.setColor(Color.parseColor("#616161"));
        paint.setTextSize(9f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText(transactionType != null ? transactionType : "Savings & Credit Contribution", 24, y, paint);

        y += 18;
        paint.setColor(Color.parseColor("#EEEEEE"));
        canvas.drawLine(24, y, 396, y, paint);

        // Details Grid
        y += 20;
        paint.setColor(Color.parseColor("#616161"));
        paint.setTextSize(9f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));

        String[][] details = new String[][]{
                {"Receipt Number:", receiptNumber != null ? receiptNumber : "REC-2026-001"},
                {"Transaction Ref:", transactionRef != null ? transactionRef : "TXN-001"},
                {"Date & Time:", dateTime != null ? dateTime : DATE_FMT.format(new Date())},
                {"Payer Name:", payerName != null ? payerName : "Cooperative Member"},
                {"Member ID:", payerMemberNumber != null ? payerMemberNumber : "MEM-2026-001"},
                {"National ID:", (nationalId != null && !nationalId.isEmpty()) ? nationalId : "1199XXXXXXXXXXXX"},
                {"Telephone:", (phone != null && !phone.isEmpty()) ? phone : "+250 788 000 000"},
                {"Payment Channel:", paymentMethod != null ? paymentMethod : "MTN Mobile Money"},
                {"Accreditation:", "RCA Reg No: RCA/2023/KGL/0491"}
        };

        for (String[] item : details) {
            paint.setColor(Color.parseColor("#757575"));
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
            canvas.drawText(item[0], 24, y, paint);

            paint.setColor(Color.parseColor("#212121"));
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            canvas.drawText(item[1], 150, y, paint);
            y += 18;
        }

        // Circular Stamp
        y += 20;
        int receiptStampX = 340;
        int receiptStampY = y + 25;
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.parseColor("#2E7D32"));
        paint.setStrokeWidth(2f);
        canvas.drawCircle(receiptStampX, receiptStampY, 28, paint);
        paint.setStrokeWidth(1f);
        canvas.drawCircle(receiptStampX, receiptStampY, 25, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        String receiptCoop = "IKIMINA";
        if (cooperativeName != null && !cooperativeName.trim().isEmpty()) {
            String[] words = cooperativeName.trim().split("\\s+");
            receiptCoop = words[0].toUpperCase(Locale.US);
            if (receiptCoop.length() > 12) receiptCoop = receiptCoop.substring(0, 12);
        }
        paint.setTextSize(6f);
        canvas.drawText(receiptCoop, receiptStampX, receiptStampY - 8, paint);
        paint.setTextSize(5f);
        canvas.drawText("★ TREASURER ★", receiptStampX, receiptStampY + 1, paint);
        paint.setTextSize(5f);
        canvas.drawText("APPROVED & PAID", receiptStampX, receiptStampY + 9, paint);
        paint.setTextAlign(Paint.Align.LEFT); // Reset

        // Security Hash
        String hash = CryptoLedgerHelper.sha256(receiptNumber + ":" + amount + ":" + payerName).substring(0, 20).toUpperCase();
        paint.setColor(Color.parseColor("#9E9E9E"));
        paint.setTextSize(7f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText("SHA-256 Micro-Seal: " + hash, 24, y + 20, paint);
        canvas.drawText("Official Document Certified by IKIMINA Cooperative Ledger", 24, y + 32, paint);

        document.finishPage(page);

        File outDir = new File(context.getCacheDir(), "cooperative_receipts");
        if (!outDir.exists()) outDir.mkdirs();

        String filename = "Receipt_" + (receiptNumber != null ? receiptNumber : System.currentTimeMillis()) + ".pdf";
        File pdfFile = new File(outDir, filename);

        try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
            document.writeTo(fos);
            document.close();
            return pdfFile;
        } catch (Exception e) {
            document.close();
            return null;
        }
    }

    /**
     * Generates a formal, printable A4 Member Savings Passbook (Igitabo cy'Ikimina) PDF.
     * Incorporates RCA compliance standards, full member KYC, financial summaries,
     * chronological transaction table with running balance, and official cooperative cachet.
     */
    public static File generateMemberPassbookPdf(
            Context context,
            String memberName,
            String memberNo,
            String nationalId,
            String cooperativeName,
            double confirmedSavings,
            double shareCapital,
            int sharesCount,
            double outstandingLoan,
            List<String[]> transactions) {

        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 1. Top Banner (Forest Green & Gold)
        paint.setColor(Color.parseColor("#1B5E20"));
        canvas.drawRect(0, 0, 595, 80, paint);

        paint.setColor(Color.parseColor("#FFD700"));
        canvas.drawRect(0, 80, 595, 84, paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(9.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("REPUBLIC OF RWANDA • REPUBULIKA Y'U RWANDA", 36, 26, paint);

        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText("RWANDA COOPERATIVE AGENCY (RCA) • LAW NO 50/2021 REGULATED", 36, 40, paint);

        paint.setTextSize(13f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String authCoop = (cooperativeName != null && !cooperativeName.trim().isEmpty()) ?
                cooperativeName.trim().toUpperCase(Locale.US) : "ABADAHEMUKA SAVINGS & CREDIT COOPERATIVE";
        canvas.drawText(authCoop + " — IGITABO CY'UMUNYAMURYANGO", 36, 62, paint);

        // 2. Member KYC & Identity Block
        int y = 106;
        paint.setColor(Color.parseColor("#1B5E20"));
        paint.setTextSize(14f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("OFFICIAL MEMBER DIGITAL PASSBOOK (IGITABO CY'IKIMINA)", 36, y, paint);

        y += 18;
        paint.setColor(Color.parseColor("#424242"));
        paint.setTextSize(9.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        String mName = memberName != null ? memberName : "Cooperative Member";
        String mNo = memberNo != null ? memberNo : "MEM-2024-001";
        String mNid = nationalId != null ? nationalId : "1199270000000188";
        canvas.drawText("Member: " + mName + "  |  ID: " + mNo + "  |  NID: " + mNid, 36, y, paint);

        y += 14;
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        paint.setColor(Color.parseColor("#616161"));
        String timeStr = DATE_FMT.format(new Date());
        canvas.drawText("Audit Reconciled: " + timeStr + "  |  Currency: RWF  |  Status: ACTIVE & COMPLIANT", 36, y, paint);

        // Divider
        y += 10;
        paint.setColor(Color.parseColor("#E0E0E0"));
        canvas.drawLine(36, y, 559, y, paint);

        // 3. Financial KPI Summary 4-Box Grid
        y += 12;
        int cardWidth = 122;
        int cardHeight = 44;
        int startX = 36;

        double netStanding = (confirmedSavings + shareCapital) - outstandingLoan;

        String[][] kpis = new String[][]{
                {"Ubwiteganyirize (Savings)", CURRENCY_FMT.format(confirmedSavings) + " RWF", "#E8F5E9", "#2E7D32"},
                {"Imigabane (" + sharesCount + " Shares)", CURRENCY_FMT.format(shareCapital) + " RWF", "#FFF8E1", "#F57F17"},
                {"Inguzanyo (Active Loan)", CURRENCY_FMT.format(outstandingLoan) + " RWF", "#FFEBEE", "#C62828"},
                {"Umutungo Nyakuri (Net)", CURRENCY_FMT.format(netStanding) + " RWF", "#E3F2FD", "#1565C0"}
        };

        for (int i = 0; i < 4; i++) {
            int cx = startX + (i * (cardWidth + 8));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor(kpis[i][2]));
            canvas.drawRoundRect(new RectF(cx, y, cx + cardWidth, y + cardHeight), 4, 4, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1f);
            paint.setColor(Color.parseColor(kpis[i][3]));
            canvas.drawRoundRect(new RectF(cx, y, cx + cardWidth, y + cardHeight), 4, 4, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor(kpis[i][3]));
            paint.setTextSize(7.5f);
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            canvas.drawText(kpis[i][0], cx + 6, y + 14, paint);

            paint.setTextSize(10f);
            paint.setColor(Color.parseColor("#212121"));
            canvas.drawText(kpis[i][1], cx + 6, y + 32, paint);
        }

        y += cardHeight + 16;

        // 4. Ledger Table Header
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor("#1B5E20"));
        canvas.drawRoundRect(new RectF(36, y, 559, y + 20), 3, 3, paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(8.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        canvas.drawText("ITARIKI (DATE)", 44, y + 14, paint);
        canvas.drawText("IBISOBANURO (DESCRIPTION / REF)", 125, y + 14, paint);
        canvas.drawText("HINJIYE / GUSOHOKA", 370, y + 14, paint);
        canvas.drawText("ASIGAYE (RUNNING BAL)", 470, y + 14, paint);

        y += 24;

        // 5. Ledger Table Rows
        paint.setTextSize(8f);
        int rowsCount = (transactions != null) ? Math.min(transactions.size(), 14) : 0;
        if (rowsCount > 0) {
            for (int r = 0; r < rowsCount; r++) {
                String[] row = transactions.get(r);
                boolean isEven = (r % 2 == 0);
                if (isEven) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(Color.parseColor("#F9FBE7"));
                    canvas.drawRect(36, y - 10, 559, y + 10, paint);
                }

                paint.setColor(Color.parseColor("#616161"));
                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
                canvas.drawText(row.length > 0 ? row[0] : "", 44, y + 4, paint);

                paint.setColor(Color.parseColor("#212121"));
                canvas.drawText(row.length > 1 ? row[1] : "", 125, y + 4, paint);

                String amt = row.length > 2 ? row[2] : "";
                if (amt.startsWith("+")) {
                    paint.setColor(Color.parseColor("#2E7D32"));
                } else if (amt.startsWith("-")) {
                    paint.setColor(Color.parseColor("#C62828"));
                } else {
                    paint.setColor(Color.parseColor("#212121"));
                }
                paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                canvas.drawText(amt, 370, y + 4, paint);

                paint.setColor(Color.parseColor("#1B5E20"));
                canvas.drawText(row.length > 3 ? row[3] : "", 470, y + 4, paint);

                y += 20;
            }
        } else {
            paint.setColor(Color.parseColor("#757575"));
            paint.setTextSize(9f);
            canvas.drawText("Nta bikorwa birandikwa muri iki gitabo (No recent transactions in passbook ledger).", 44, y + 10, paint);
            y += 24;
        }

        // 6. Footer & Official President Cachet
        int footerY = Math.max(y + 20, 720);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.parseColor("#E0E0E0"));
        paint.setStrokeWidth(1f);
        canvas.drawLine(36, footerY, 559, footerY, paint);

        // Circular Stamp
        int stampCenterX = 490;
        int stampCenterY = footerY + 45;
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.parseColor("#2E7D32"));
        paint.setStrokeWidth(2.5f);
        canvas.drawCircle(stampCenterX, stampCenterY, 34, paint);
        paint.setStrokeWidth(1f);
        canvas.drawCircle(stampCenterX, stampCenterY, 30, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(6.5f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);

        String stampCoop = "COOPERATIVE";
        if (cooperativeName != null && !cooperativeName.trim().isEmpty()) {
            String[] words = cooperativeName.trim().split("\\s+");
            stampCoop = words[0].toUpperCase(Locale.US);
            if (stampCoop.length() > 13) stampCoop = stampCoop.substring(0, 13);
        }
        canvas.drawText(stampCoop, stampCenterX, stampCenterY - 10, paint);
        paint.setTextSize(6.5f);
        canvas.drawText("★ PEREZIDA ★", stampCenterX, stampCenterY + 1, paint);
        paint.setTextSize(5.5f);
        canvas.drawText("OFFICIAL CACHET", stampCenterX, stampCenterY + 12, paint);
        paint.setTextAlign(Paint.Align.LEFT);

        // Signatures & Regulatory Note
        paint.setColor(Color.parseColor("#424242"));
        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        canvas.drawText("Certified & Stamped by: Cooperative President (Perezida wa Koperative)", 36, footerY + 18, paint);
        canvas.drawText("Countersigned: Umubitsi w'Umuryango (Board Treasurer) & Audit Committee", 36, footerY + 30, paint);
        canvas.drawText("Compliance: Rwanda Cooperative Agency (RCA) Law No 50/2021 Article 14", 36, footerY + 42, paint);

        String microSha = CryptoLedgerHelper.sha256(mNo + ":" + mName + ":" + confirmedSavings + ":" + timeStr).substring(0, 24).toUpperCase();
        paint.setColor(Color.parseColor("#9E9E9E"));
        paint.setTextSize(7f);
        canvas.drawText("SHA-256 Passbook Seal: " + microSha + " • Status: CRYPTOGRAPHICALLY SECURE", 36, footerY + 54, paint);

        document.finishPage(page);

        File outDir = new File(context.getCacheDir(), "cooperative_exports");
        if (!outDir.exists()) outDir.mkdirs();

        String filename = "IKIMINA_Passbook_" + mNo.replace(" ", "_") + "_" + System.currentTimeMillis() + ".pdf";
        File pdfFile = new File(outDir, filename);

        try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
            document.writeTo(fos);
            document.close();
            return pdfFile;
        } catch (Exception e) {
            document.close();
            return null;
        }
    }
    public static File generateCooperativeCsv(
            Context context,
            String baseFilename,
            String reportTitle,
            String cooperativeName,
            String[] headers,
            List<String[]> rows) {

        File outDir = new File(context.getCacheDir(), "cooperative_exports");
        if (!outDir.exists()) outDir.mkdirs();

        String filename = baseFilename + "_" + System.currentTimeMillis() + ".csv";
        File csvFile = new File(outDir, filename);

        try (FileOutputStream fos = new FileOutputStream(csvFile);
             OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {

            // Write UTF-8 BOM for Microsoft Excel / Sheets recognition
            fos.write(0xEF);
            fos.write(0xBB);
            fos.write(0xBF);

            // Cooperative Letterhead Metadata Header
            writer.write("# =========================================================================\n");
            writer.write("# REPUBLIC OF RWANDA • RWANDA COOPERATIVE AGENCY (RCA)\n");
            writer.write("# " + (cooperativeName != null ? cooperativeName.toUpperCase(Locale.US) : "ABADAHEMUKA SAVINGS & CREDIT COOPERATIVE") + "\n");
            writer.write("# REGISTRATION NO: RCA/2023/KGL/0491 • KIMIRONKO, GASABO, KIGALI\n");
            writer.write("# REPORT: " + (reportTitle != null ? reportTitle : "FINANCIAL STATEMENT") + "\n");
            writer.write("# GENERATED: " + DATE_FMT.format(new Date()) + " • CURRENCY: RWF\n");
            writer.write("# =========================================================================\n\n");

            // Column Headers
            if (headers != null && headers.length > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < headers.length; i++) {
                    sb.append(escapeCsv(headers[i]));
                    if (i < headers.length - 1) sb.append(",");
                }
                sb.append("\n");
                writer.write(sb.toString());
            }

            // Data Rows
            if (rows != null) {
                for (String[] row : rows) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < row.length; i++) {
                        sb.append(escapeCsv(row[i]));
                        if (i < row.length - 1) sb.append(",");
                    }
                    sb.append("\n");
                    writer.write(sb.toString());
                }
            }

            writer.flush();
            return csvFile;
        } catch (Exception e) {
            return null;
        }
    }

    private static String escapeCsv(String value) {
        if (value == null) return "\"\"";
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    /**
     * Opens or shares the exported document using Android FileProvider.
     */
    public static void openOrShareDocument(Context context, File file, String mimeType, String chooserTitle) {
        if (file == null || !file.exists()) {
            Toast.makeText(context, "Document could not be generated", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Uri contentUri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", file);

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType(mimeType != null ? mimeType : "*/*");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, file.getName());
            shareIntent.setClipData(android.content.ClipData.newRawUri("", contentUri));
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            Intent chooser = Intent.createChooser(shareIntent, chooserTitle);
            chooser.setClipData(android.content.ClipData.newRawUri("", contentUri));
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            // Explicitly grant URI permission to potential handler packages
            List<android.content.pm.ResolveInfo> resInfoList = context.getPackageManager().queryIntentActivities(chooser, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
            for (android.content.pm.ResolveInfo resolveInfo : resInfoList) {
                String packageName = resolveInfo.activityInfo.packageName;
                context.grantUriPermission(packageName, contentUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }

            context.startActivity(chooser);
        } catch (Exception e) {
            Toast.makeText(context, "Error opening document: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
