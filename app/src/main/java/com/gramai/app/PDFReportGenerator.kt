package com.gramai.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.itextpdf.kernel.colors.ColorConstants
import com.itextpdf.kernel.font.PdfFontFactory
import com.itextpdf.kernel.geom.PageSize
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Text
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.HorizontalAlignment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class PDFReportGenerator(private val context: Context) {

    data class ReportData(
        val reportId: String,
        val date: String,
        val time: String,
        val victimName: String,
        val victimPhone: String,
        val victimVillage: String,
        val victimPincode: String,
        val victimVillageId: String,
        val scamType: String,
        val scamConfidence: Double,
        val scamMessage: String,
        val policeStation: String,
        val policeAddress: String,
        val policePhone: String,
        val policeEmail: String
    )

    fun generatePDF(data: ReportData): File? {
        return try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "Police_Report_$timeStamp.pdf"
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)

            val writer = PdfWriter(FileOutputStream(file))
            val pdfDoc = PdfDocument(writer)
            pdfDoc.setDefaultPageSize(PageSize.A4)
            val document = Document(pdfDoc)
            document.setMargins(36f, 36f, 36f, 36f)

            // Header Section
            val title = Paragraph()
                .add(Text("FORM-A: OFFICIAL CYBER CRIME INCIDENT REPORT\n").setBold().setFontSize(16f))
                .add(Text("INTEGRATED CYBER CELL • MINISTRY OF HOME AFFAIRS, INDIA\n").setFontSize(10f))
                .add(Text("Auto-Generated via GramAI Cyber Protection Shield").setFontSize(9f).setItalic())
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(15f)
            document.add(title)

            // Reference Info Block
            val refTable = Table(floatArrayOf(150f, 370f))
            refTable.addCell(Cell().add(Paragraph("Report Reference ID").setBold().setFontSize(10f)).setBackgroundColor(ColorConstants.LIGHT_GRAY))
            refTable.addCell(Cell().add(Paragraph("CR/GRAMAI/${data.reportId}").setFontSize(10f)))
            refTable.addCell(Cell().add(Paragraph("Filing Date & Time").setBold().setFontSize(10f)).setBackgroundColor(ColorConstants.LIGHT_GRAY))
            refTable.addCell(Cell().add(Paragraph("${data.date} at ${data.time}").setFontSize(10f)))
            refTable.addCell(Cell().add(Paragraph("Origin Shield Node").setBold().setFontSize(10f)).setBackgroundColor(ColorConstants.LIGHT_GRAY))
            refTable.addCell(Cell().add(Paragraph("${data.victimVillage} Cyber Shield (PIN: ${data.victimPincode})").setFontSize(10f)))
            refTable.setMarginBottom(15f)
            document.add(refTable)

            // I. Victim Details Section
            document.add(Paragraph("I. COMPLAINANT (VICTIM) DATA").setBold().setFontSize(12f).setMarginBottom(5f))
            val victimTable = Table(floatArrayOf(150f, 370f))
            victimTable.addCell(Cell().add(Paragraph("Full Name").setBold().setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph(data.victimName).setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph("Contact Number").setBold().setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph(data.victimPhone).setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph("Village ID").setBold().setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph(data.victimVillageId).setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph("Permanent Village").setBold().setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph(data.victimVillage).setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph("Postal Pincode").setBold().setFontSize(10f)))
            victimTable.addCell(Cell().add(Paragraph(data.victimPincode).setFontSize(10f)))
            victimTable.setMarginBottom(15f)
            document.add(victimTable)

            // II. Offense Details Section
            document.add(Paragraph("II. SUSPECTED CRIME & OFFENSE EVIDENCE").setBold().setFontSize(12f).setMarginBottom(5f))
            val scamTable = Table(floatArrayOf(150f, 370f))
            scamTable.addCell(Cell().add(Paragraph("Incident Category").setBold().setFontSize(10f)))
            scamTable.addCell(Cell().add(Paragraph(data.scamType).setFontSize(10f)))
            scamTable.addCell(Cell().add(Paragraph("Scan Confidence").setBold().setFontSize(10f)))
            scamTable.addCell(Cell().add(Paragraph("${(data.scamConfidence * 100).toInt()}% (Inference Verified)").setFontSize(10f)))
            scamTable.addCell(Cell().add(Paragraph("Exact Evidence Text").setBold().setFontSize(10f)))
            scamTable.addCell(Cell().add(Paragraph("\"${data.scamMessage}\"").setFontSize(10f).setItalic()).setBackgroundColor(ColorConstants.LIGHT_GRAY))
            scamTable.setMarginBottom(15f)
            document.add(scamTable)

            // III. Police Station Details
            document.add(Paragraph("III. JURISDICTION & ASSIGNED STATION").setBold().setFontSize(12f).setMarginBottom(5f))
            val policeTable = Table(floatArrayOf(150f, 370f))
            policeTable.addCell(Cell().add(Paragraph("Assigned Station").setBold().setFontSize(10f)))
            policeTable.addCell(Cell().add(Paragraph(data.policeStation).setFontSize(10f)))
            policeTable.addCell(Cell().add(Paragraph("Station Address").setBold().setFontSize(10f)))
            policeTable.addCell(Cell().add(Paragraph(data.policeAddress).setFontSize(10f)))
            policeTable.addCell(Cell().add(Paragraph("Station Phone").setBold().setFontSize(10f)))
            policeTable.addCell(Cell().add(Paragraph(data.policePhone).setFontSize(10f)))
            policeTable.addCell(Cell().add(Paragraph("Station Email").setBold().setFontSize(10f)))
            policeTable.addCell(Cell().add(Paragraph(data.policeEmail).setFontSize(10f)))
            policeTable.setMarginBottom(20f)
            document.add(policeTable)

            // Legal Declaration
            val declaration = Paragraph()
                .add(Text("DECLARATION\n").setBold().setFontSize(10f))
                .add(Text("I hereby declare that the details provided above are true, accurate and authentic to the best of my knowledge. This incident report is generated automatically by the GramAI Cyber Shield System upon scam verification.").setFontSize(9f))
                .setMarginBottom(35f)
            document.add(declaration)

            // Signature & Seal blocks side-by-side
            val sigTable = Table(floatArrayOf(260f, 260f))
            
            val cellSig = Cell().add(Paragraph("[Digitally Verified Signature]\nGramAI Cyber Protection Shield\n(Complainant Signature)").setFontSize(9f).setTextAlignment(TextAlignment.CENTER))
            cellSig.setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
            sigTable.addCell(cellSig)
            
            val cellSeal = Cell().add(Paragraph("_____________________________\nJurisdictional Duty Officer Seal\n(Signature / Office Stamp)").setFontSize(9f).setTextAlignment(TextAlignment.CENTER))
            cellSeal.setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
            sigTable.addCell(cellSeal)
            
            document.add(sigTable)

            document.close()
            file

        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun sharePDF(file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(shareIntent, "Share Police Report"))
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(context, "Error sharing PDF: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}