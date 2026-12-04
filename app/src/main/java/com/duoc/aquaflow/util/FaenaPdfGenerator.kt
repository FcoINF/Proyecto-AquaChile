package com.duoc.aquaflow.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.duoc.aquaflow.data.local.EvidenciasFotos
import com.duoc.aquaflow.model.*
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FaenaPdfGenerator {
    @Throws(IOException::class)
    fun generar(context: Context, faena: FaenaGuardada): Uri {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            throw IOException("La descarga en Descargas requiere Android 10 o superior.")
        }

        val apertura = faena.resumen.apertura
        val identificador = apertura.id
            .takeIf { it.isNotBlank() }
            ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
            ?: SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "Informe_Faena_$identificador.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("No se pudo crear el archivo PDF en Descargas.")
        val emittedAt = System.currentTimeMillis()

        try {
            val countingDocument = PdfDocument()
            val pageCount = try {
                PdfReportWriter(
                    context,
                    countingDocument,
                    totalPages = 1,
                    renderPhotos = false,
                    emittedAt = emittedAt
                )
                    .write(faena)
            } finally {
                countingDocument.close()
            }

            val document = PdfDocument()
            try {
                PdfReportWriter(
                    context,
                    document,
                    pageCount,
                    renderPhotos = true,
                    emittedAt = emittedAt
                ).write(faena)
                val output = resolver.openOutputStream(uri)
                    ?: throw IOException("No se pudo abrir el archivo PDF para escribir.")
                output.use { document.writeTo(it) }
            } finally {
                document.close()
            }

            val published = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            if (resolver.update(uri, published, null, null) <= 0) {
                throw IOException("No se pudo publicar el PDF en Descargas.")
            }
            return uri
        } catch (error: IOException) {
            resolver.delete(uri, null, null)
            throw error
        } catch (error: RuntimeException) {
            resolver.delete(uri, null, null)
            throw error
        }
    }
}

private data class CampoPdf(val etiqueta: String, val valor: String)

private data class FotoPdf(
    val equipo: String,
    val rol: String,
    val uri: String?,
    val metadata: MetadatosFoto?
)

private class PdfReportWriter(
    private val context: Context,
    private val document: PdfDocument,
    private val totalPages: Int,
    private val renderPhotos: Boolean,
    private val emittedAt: Long
) {
    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 38f
    private val contentWidth = pageWidth - margin * 2
    private val contentBottom = pageHeight - margin - 30f
    private val gridGap = 9f
    private val photoCardHeight = 205f
    private val photoMaxWidth = 640
    private val photoMaxHeight = 300

    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(38, 51, 61)
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(91, 108, 120)
        textSize = 7.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(103, 116, 126)
        textSize = 7.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(17, 74, 96)
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 17f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val bannerValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val bannerLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(194, 219, 228)
        textSize = 7f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(248, 250, 251)
        style = Paint.Style.FILL
    }
    private val sectionFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(233, 242, 245)
        style = Paint.Style.FILL
    }
    private val photoFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(242, 246, 248)
        style = Paint.Style.FILL
    }
    private val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(12, 52, 70)
        style = Paint.Style.FILL
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(24, 126, 145)
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(215, 224, 229)
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
    }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(207, 220, 226)
        strokeWidth = 0.8f
    }
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private var pageNumber = 0
    private lateinit var page: PdfDocument.Page
    private lateinit var canvas: Canvas
    private var y = 0f

    fun write(faena: FaenaGuardada): Int {
        startPage()
        drawBanner(faena)

        val resumen = faena.resumen
        val apertura = resumen.apertura

        section("IDENTIFICACIÓN Y APERTURA")
        grid(
            CampoPdf("Centro de cultivo", apertura.centroCultivo),
            CampoPdf("Folio / ID de faena", apertura.id.ifBlank { "Sin ID" }),
            CampoPdf("Fecha", apertura.fecha),
            CampoPdf("Hora", apertura.hora),
            CampoPdf("Buzo técnico", apertura.buzoAsignado),
            CampoPdf("ID del buzo", apertura.buzoId),
            CampoPdf("Categoría", apertura.categoria.etiqueta),
            CampoPdf("Supervisor a cargo", apertura.supervisorACargo),
            CampoPdf("Condiciones verificadas", yesNo(apertura.condicionesListas)),
            CampoPdf("Embarcación lista", yesNo(apertura.embarcacionLista)),
            CampoPdf("Comunicaciones operativas", yesNo(apertura.comunicacionesOperativas))
        )

        section("CHEQUEO MÉDICO Y BUZOS")
        grid(
            CampoPdf("Edad del buzo", "${apertura.edadBuzo} años"),
            CampoPdf("IMC", apertura.imcBuzo.toString()),
            CampoPdf("Puntaje Calbuco", apertura.puntajeCalbuco?.toString() ?: "Sin registro"),
            CampoPdf("Examen preocupacional", yesNo(apertura.examenPreocupacionalVigente)),
            CampoPdf("Vigencia del examen", apertura.vigenciaExamenPreocupacional),
            CampoPdf("Test de esfuerzo", yesNo(apertura.testEsfuerzoVigente)),
            CampoPdf("Vigencia del test", apertura.vigenciaTestEsfuerzo),
            CampoPdf("Buzo de emergencia disponible", yesNo(apertura.buzoEmergenciaDisponible)),
            CampoPdf("Buzo de reserva", apertura.buzoEmergencia?.nombre ?: "Sin asignar"),
            CampoPdf("ID del buzo de reserva", apertura.buzoEmergencia?.id ?: "Sin asignar")
        )

        section("METEOROLOGÍA MARÍTIMA")
        val meteorologia = apertura.meteorologia
        if (meteorologia == null) {
            wideField("Registro", "No hay datos meteorológicos guardados en la apertura.")
        } else {
            grid(
                CampoPdf("Consultada", dateTime(meteorologia.consultadaEn)),
                CampoPdf("Hora del modelo", dateTime(meteorologia.horaModelo)),
                CampoPdf("Latitud del modelo", meteorologia.latitudModelo.toString()),
                CampoPdf("Longitud del modelo", meteorologia.longitudModelo.toString()),
                CampoPdf("Altura de ola", meteorologia.alturaOla?.let { "$it m" } ?: "Sin dato"),
                CampoPdf("Período de ola", meteorologia.periodoOla?.let { "$it s" } ?: "Sin dato"),
                CampoPdf("Dirección de ola", meteorologia.direccionOla?.let { "$it°" } ?: "Sin dato"),
                CampoPdf("Temperatura superficial", meteorologia.temperaturaSuperficial?.let { "$it °C" } ?: "Sin dato")
            )
        }

        section("ENCUESTA DE SALUD")
        writeHealthSurvey(resumen.encuesta)

        section("CHECKLIST DE EQUIPOS")
        val checklist = resumen.checklist
        if (checklist == null) {
            wideField("Estado", "Checklist sin registrar.")
        } else {
            val conformes = checklist.items.count { it.estado == EstadoEquipo.CUMPLE }
            val fotos = photoCards(checklist, apertura)
            grid(
                CampoPdf("Estado de sección", checklist.estado.texto),
                CampoPdf("Equipos conformes", "$conformes de ${checklist.items.size}"),
                CampoPdf("Fotos registradas", checklist.fotosEvidencia.size.toString()),
                CampoPdf("ID de faena", checklist.idFaena)
            )
            checklist.items.forEachIndexed { index, item ->
                wideField(
                    "Equipo ${index + 1} · ${item.titulo}",
                    listOf(
                        item.descripcion.takeIf(String::isNotBlank),
                        "Estado: ${item.estado.name} · Categoría: ${item.categoria.ifBlank { "Sin categoría" }}",
                        "Etiqueta: ${item.badge.ifBlank { "Sin etiqueta" }}",
                        "Notas: ${item.notas.ifBlank { "Sin notas" }}"
                    ).filterNotNull().joinToString("\n")
                )
            }
            if (fotos.isNotEmpty()) {
                section("EVIDENCIAS FOTOGRÁFICAS", photoCardHeight + 8f)
                photoGrid(fotos)
            }
        }

        section("ANÁLISIS SEGURO DE TRABAJO (AST)")
        val ast = resumen.ast
        if (ast == null) {
            wideField("Estado", "AST sin registrar.")
        } else {
            grid(
                CampoPdf("Estado de sección", ast.estado.texto),
                CampoPdf("Tipología", ast.tipologia),
                CampoPdf("Requiere nuevo AST", yesNo(ast.requiereNuevoAst)),
                CampoPdf("Resultado", ast.resultado.texto)
            )
            ast.respuestas.forEachIndexed { index, respuesta ->
                val pregunta = PREGUNTAS_AST.getOrNull(index)?.texto ?: "Pregunta ${index + 1}"
                wideField(pregunta, yesNo(respuesta))
            }
            ast.pasos.forEachIndexed { index, paso ->
                wideField(
                    "Paso ${index + 1} · ${paso.tarea}",
                    "Peligro: ${paso.peligro}\nMedida de control: ${paso.control}\nRiesgo crítico: ${yesNo(paso.critico)}"
                )
            }
        }

        section("CHECKLIST DE TAREAS")
        val tareas = resumen.tareas
        if (tareas == null) {
            wideField("Estado", "Tareas sin registrar.")
        } else {
            wideField("Estado de sección", tareas.estado.texto)
            tareas.items.forEachIndexed { index, tarea ->
                wideField(
                    "Tarea ${index + 1} · ${tarea.descripcion}",
                    "Verificada: ${yesNo(tarea.verificada)}\nRiesgos: ${tarea.riesgos ?: "Sin riesgos adicionales registrados"}"
                )
            }
        }

        section("INICIO")
        faena.inicio?.let {
            grid(
                CampoPdf("Iniciado por", it.iniciadoPor),
                CampoPdf("Fecha y hora", dateTime(it.iniciadoEn))
            )
        } ?: wideField("Registro", "La faena no ha sido iniciada.")

        section("DECISIÓN")
        faena.decision?.let {
            grid(
                CampoPdf("Decisión", it.decision.texto),
                CampoPdf("Decidida por", it.decididoPor)
            )
            wideField("Motivo", it.motivo.ifBlank { "Sin motivo" })
        } ?: wideField("Registro", "Sin decisión registrada.")

        section("CIERRE")
        faena.cierre?.let { cierre ->
            grid(
                CampoPdf("Duración", "${cierre.duracionMinutos} min"),
                CampoPdf("Revisión de salida", yesNo(cierre.revisionSalida)),
                CampoPdf("Cerrado por", cierre.cerradoPor.ifBlank { "Sin dato" }),
                CampoPdf(
                    "Fecha y hora de cierre",
                    cierre.cerradoEn.takeIf { it > 0L }?.let(::dateTime) ?: "Sin dato"
                )
            )
            wideField("Observaciones", cierre.observaciones.ifBlank { "Sin observaciones" })
            cierre.saludSalida?.let {
                wideField("Encuesta de salud de salida", "Registrada")
                writeHealthSurvey(it)
            }
            cierre.mediciones?.let { mediciones ->
                grid(
                    CampoPdf("Origen de mediciones", mediciones.origen.texto),
                    CampoPdf("Tiempo de fondo", "${mediciones.tiempoFondoMinutos} min"),
                    CampoPdf("Profundidad máxima", "${mediciones.profundidadMaximaMetros} m"),
                    CampoPdf("Descenso máximo", "${mediciones.descensoMaximo} m/min"),
                    CampoPdf("Ascenso máximo", "${mediciones.ascensoMaximo} m/min")
                )
                wideField("Alertas de medición", mediciones.alertas.joinToString().ifBlank { "Ninguna" })
            }
        } ?: wideField("Registro", "Sin cierre registrado.")

        if (faena.intentosBloqueados.isNotEmpty()) {
            section("INTENTOS BLOQUEADOS")
            faena.intentosBloqueados.forEachIndexed { index, intento ->
                grid(
                    CampoPdf("Intento ${index + 1} · responsable", intento.responsable),
                    CampoPdf("Fecha y hora", dateTime(intento.fecha)),
                    CampoPdf("Acción", intento.accion)
                )
                wideField("Motivo", intento.motivo)
            }
        }

        finishPage()
        return pageNumber
    }

    private fun drawBanner(faena: FaenaGuardada) {
        val top = margin
        val height = 126f
        val bounds = RectF(margin, top, pageWidth - margin, top + height)
        canvas.drawRoundRect(bounds, 12f, 12f, bannerPaint)
        canvas.drawRoundRect(RectF(margin, top, margin + 6f, top + height), 3f, 3f, accentPaint)
        canvas.drawText("INFORME DE FAENA DE BUCEO", margin + 18f, top + 31f, titlePaint)
        canvas.drawText("AquaFlow · Emitido ${dateTime(emittedAt)}", margin + 19f, top + 49f, bannerLabelPaint)

        val apertura = faena.resumen.apertura
        val rowTop = top + 72f
        val columnWidth = (contentWidth - 36f) / 3f
        drawBannerValue("CENTRO DE CULTIVO", apertura.centroCultivo.ifBlank { "Sin dato" }, margin + 18f, rowTop, columnWidth)
        drawBannerValue("FOLIO / ID", apertura.id.ifBlank { "Sin ID" }, margin + 18f + columnWidth, rowTop, columnWidth)
        drawBannerValue("ESTADO", faena.estado.name.replace('_', ' '), margin + 18f + columnWidth * 2, rowTop, columnWidth)
        y = top + height + 18f
    }

    private fun drawBannerValue(label: String, value: String, left: Float, top: Float, width: Float) {
        canvas.drawText(label, left, top, bannerLabelPaint)
        val lines = wrap(value, bannerValuePaint, width - 10f).take(2)
        drawLines(lines, left, top + 15f, bannerValuePaint, 10f)
    }

    private fun section(title: String, nextBlockHeight: Float = 45f) {
        ensureSpace(36f + nextBlockHeight)
        val bounds = RectF(margin, y, pageWidth - margin, y + 27f)
        canvas.drawRoundRect(bounds, 6f, 6f, sectionFillPaint)
        canvas.drawRoundRect(RectF(margin, y, margin + 4f, y + 27f), 2f, 2f, accentPaint)
        canvas.drawText(title, margin + 12f, y + 18f, sectionPaint)
        y += 36f
    }

    private fun grid(vararg fields: CampoPdf) {
        fields.toList().chunked(2).forEach { row ->
            val gap = gridGap
            val cellWidth = (contentWidth - gap) / 2f
            val layouts = row.map { field ->
                val labelLines = wrap(field.etiqueta, labelPaint, cellWidth - 20f)
                val valueLines = wrap(field.valor.ifBlank { "Sin dato" }, inkPaint, cellWidth - 20f)
                val height = 10f + labelLines.size * 10f + 3f + valueLines.size * 13f + 9f
                Triple(field, labelLines, valueLines) to height
            }
            val height = layouts.maxOf { it.second }
            ensureSpace(height + 7f)
            row.forEachIndexed { index, _ ->
                val left = margin + index * (cellWidth + gap)
                val bounds = RectF(left, y, left + cellWidth, y + height)
                canvas.drawRoundRect(bounds, 6f, 6f, cardFillPaint)
                canvas.drawRoundRect(bounds, 6f, 6f, borderPaint)
                val (content, _) = layouts[index]
                val (field, labelLines, valueLines) = content
                var baseline = y + 10f + labelPaint.textSize
                drawLines(labelLines, left + 10f, baseline, labelPaint, 10f)
                baseline += labelLines.size * 10f + 3f
                drawLines(valueLines, left + 10f, baseline, inkPaint, 13f)
            }
            y += height + 7f
        }
    }

    private fun wideField(label: String, value: String) {
        val horizontalPadding = 11f
        val textWidth = contentWidth - horizontalPadding * 2
        val labelLines = wrap(label, labelPaint, textWidth)
        val valueLines = wrap(value.ifBlank { "Sin dato" }, inkPaint, textWidth)
        val height = 10f + labelLines.size * 10f + 3f + valueLines.size * 13f + 9f
        ensureSpace(height + 7f)
        val bounds = RectF(margin, y, pageWidth - margin, y + height)
        canvas.drawRoundRect(bounds, 6f, 6f, cardFillPaint)
        canvas.drawRoundRect(bounds, 6f, 6f, borderPaint)
        var baseline = y + 10f + labelPaint.textSize
        drawLines(labelLines, margin + horizontalPadding, baseline, labelPaint, 10f)
        baseline += labelLines.size * 10f + 3f
        drawLines(valueLines, margin + horizontalPadding, baseline, inkPaint, 13f)
        y += height + 7f
    }

    private fun writeHealthSurvey(encuesta: EncuestaSalud?) {
        if (encuesta == null) {
            wideField("Registro", "Sin encuesta de salud registrada.")
            return
        }
        grid(
            CampoPdf("Estado de sección", encuesta.estado.texto),
            CampoPdf("Nivel", encuesta.nivel.texto),
            CampoPdf("Presión sistólica", encuesta.sistolica.toString()),
            CampoPdf("Presión diastólica", encuesta.diastolica.toString()),
            CampoPdf("Saturación", "${encuesta.saturacion}%")
        )
        encuesta.respuestas.forEach { (pregunta, respuesta) ->
            wideField(pregunta, yesNo(respuesta))
        }
        wideField("Alertas", encuesta.alertasEncuesta.joinToString().ifBlank { "Ninguna" })
    }

    private fun photoCards(checklist: ChecklistFaena, apertura: PreChequeo): List<FotoPdf> {
        val titular = checklist.fotosAsociadasPorEquipo()
        val reserva = checklist.fotosDelBuzoReserva(apertura.buzoEmergencia?.id)
        val cards = mutableListOf<FotoPdf>()
        checklist.items.forEach { equipo ->
            val uriTitular = titular[equipo.id]
            cards += FotoPdf(
                equipo.titulo,
                "Buzo técnico · ${apertura.buzoAsignado.ifBlank { "Sin asignar" }}",
                uriTitular,
                uriTitular?.let(checklist.metadatosPorFoto::get)
            )
            if (apertura.buzoEmergencia != null) {
                val uriReserva = reserva[equipo.id]
                cards += FotoPdf(
                    equipo.titulo,
                    "Buzo de reserva · ${apertura.buzoEmergencia.nombre}",
                    uriReserva,
                    uriReserva?.let(checklist.metadatosPorFoto::get)
                )
            }
        }
        val asociadas = titular.values.toSet() + reserva.values.toSet()
        checklist.fotosEvidencia.filterNot { it in asociadas }.forEachIndexed { index, uri ->
            cards += FotoPdf(
                "Evidencia adicional ${index + 1}",
                "Checklist",
                uri,
                checklist.metadatosPorFoto[uri]
            )
        }
        return cards
    }

    private fun photoGrid(photos: List<FotoPdf>) {
        val cellWidth = (contentWidth - gridGap) / 2f
        photos.chunked(2).forEach { row ->
            ensureSpace(photoCardHeight + 8f)
            row.forEachIndexed { index, photo ->
                drawPhotoCard(margin + index * (cellWidth + gridGap), y, cellWidth, photoCardHeight, photo)
            }
            y += photoCardHeight + 8f
        }
    }

    private fun drawPhotoCard(left: Float, top: Float, width: Float, height: Float, photo: FotoPdf) {
        val bounds = RectF(left, top, left + width, top + height)
        canvas.drawRoundRect(bounds, 7f, 7f, cardFillPaint)
        canvas.drawRoundRect(bounds, 7f, 7f, borderPaint)

        val textLeft = left + 10f
        val textWidth = width - 20f
        val titleLines = wrap(photo.equipo, sectionPaint, textWidth).take(2)
        val roleLines = wrap(photo.rol, smallPaint, textWidth).take(2)
        drawLines(titleLines, textLeft, top + 12f + sectionPaint.textSize, sectionPaint, 11f)
        val roleTop = top + 18f + titleLines.size * 11f
        drawLines(roleLines, textLeft, roleTop + smallPaint.textSize, smallPaint, 9f)

        val imageTop = top + 60f
        val imageBounds = RectF(left + 10f, imageTop, left + width - 10f, imageTop + 104f)
        canvas.drawRoundRect(imageBounds, 4f, 4f, photoFillPaint)
        canvas.drawRoundRect(imageBounds, 4f, 4f, borderPaint)
        if (renderPhotos) {
            drawPhoto(photo, imageBounds)
        } else {
            drawMissingPhoto(imageBounds)
        }

        val metadata = listOfNotNull(
            photo.metadata?.capturadaPor?.takeIf(String::isNotBlank)?.let { "Capturada por: $it" },
            photo.metadata?.capturadaEn?.let { "Fecha: ${dateTime(it)}" }
        ).joinToString(" · ")
        if (metadata.isNotBlank()) {
            drawLines(wrap(metadata, smallPaint, textWidth).take(2), textLeft, top + 180f, smallPaint, 9f)
        }
    }

    private fun drawPhoto(photo: FotoPdf, bounds: RectF) {
        val reference = photo.uri?.takeIf(String::isNotBlank)
        val decoded = try {
            reference?.let {
                EvidenciasFotos.cargarBitmap(context, Uri.parse(it), photoMaxWidth)
            }
        } catch (_: Exception) {
            null
        } catch (_: OutOfMemoryError) {
            null
        }
        if (decoded == null) {
            drawMissingPhoto(bounds)
            return
        }

        val thumbnail = try {
            thumbnail(decoded)
        } catch (_: Exception) {
            if (!decoded.isRecycled) decoded.recycle()
            null
        } catch (_: OutOfMemoryError) {
            if (!decoded.isRecycled) decoded.recycle()
            null
        }
        if (thumbnail == null) {
            drawMissingPhoto(bounds)
            return
        }

        try {
            val scale = minOf(
                bounds.width() / thumbnail.width,
                bounds.height() / thumbnail.height
            )
            val drawWidth = thumbnail.width * scale
            val drawHeight = thumbnail.height * scale
            val destination = RectF(
                bounds.centerX() - drawWidth / 2f,
                bounds.centerY() - drawHeight / 2f,
                bounds.centerX() + drawWidth / 2f,
                bounds.centerY() + drawHeight / 2f
            )
            canvas.drawBitmap(thumbnail, null, destination, imagePaint)
        } finally {
            if (!thumbnail.isRecycled) thumbnail.recycle()
        }
    }

    private fun thumbnail(source: Bitmap): Bitmap {
        val scale = minOf(
            photoMaxWidth.toFloat() / source.width,
            photoMaxHeight.toFloat() / source.height,
            1f
        )
        val width = (source.width * scale).toInt().coerceAtLeast(1)
        val height = (source.height * scale).toInt().coerceAtLeast(1)
        if (width == source.width && height == source.height) return source
        return Bitmap.createScaledBitmap(source, width, height, true).also {
            if (it !== source && !source.isRecycled) source.recycle()
        }
    }

    private fun drawMissingPhoto(bounds: RectF) {
        val text = "Sin evidencia fotográfica"
        val baseline = bounds.centerY() - (smallPaint.ascent() + smallPaint.descent()) / 2f
        val left = bounds.centerX() - smallPaint.measureText(text) / 2f
        canvas.drawText(text, left, baseline, smallPaint)
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.split('\n').forEach { raw ->
            var remaining = raw.trim()
            if (remaining.isEmpty()) {
                result += ""
            } else {
                while (remaining.isNotEmpty()) {
                    val count = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                    var end = count
                    if (count < remaining.length) {
                        val space = remaining.lastIndexOf(' ', count - 1)
                        if (space > 0) end = space
                    }
                    result += remaining.substring(0, end).trimEnd()
                    remaining = remaining.substring(end).trimStart()
                }
            }
        }
        return result
    }

    private fun drawLines(lines: List<String>, left: Float, firstBaseline: Float, paint: Paint, leading: Float) {
        lines.forEachIndexed { index, line ->
            canvas.drawText(line, left, firstBaseline + index * leading, paint)
        }
    }

    private fun ensureSpace(required: Float) {
        if (y + required > contentBottom) nextPage()
    }

    private fun startPage() {
        pageNumber++
        page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        canvas = page.canvas
        if (pageNumber == 1) {
            y = margin
        } else {
            val header = RectF(margin, margin, pageWidth - margin, margin + 35f)
            canvas.drawRoundRect(header, 6f, 6f, bannerPaint)
            canvas.drawText("INFORME DE FAENA DE BUCEO", margin + 12f, margin + 22f, bannerValuePaint)
            y = margin + 47f
        }
    }

    private fun nextPage() {
        finishPage()
        startPage()
    }

    private fun finishPage() {
        val footerY = pageHeight - margin + 7f
        canvas.drawLine(margin, footerY - 13f, pageWidth - margin, footerY - 13f, dividerPaint)
        val footer = "Emitido ${dateTime(emittedAt)}   ·   Página $pageNumber de $totalPages"
        canvas.drawText(footer, margin, footerY, smallPaint)
        document.finishPage(page)
    }

    private fun yesNo(value: Boolean?): String = when (value) {
        true -> "Sí"
        false -> "No"
        null -> "Sin respuesta"
    }

    private fun dateTime(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
}
