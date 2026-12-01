package com.duoc.aquaflow.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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

        try {
            val document = PdfDocument()
            try {
                PdfReportWriter(document).write(faena)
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

private class PdfReportWriter(private val document: PdfDocument) {
    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 44f
    private val contentBottom = pageHeight - margin - 24f
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(45, 55, 65)
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(100, 110, 120)
        textSize = 9f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(15, 66, 94)
        textSize = 21f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(15, 91, 123)
        textSize = 13f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private var pageNumber = 0
    private lateinit var page: PdfDocument.Page
    private lateinit var canvas: Canvas
    private var y = 0f

    fun write(faena: FaenaGuardada) {
        startPage()
        wrappedText("Informe de Faena - AquaFlow", titlePaint)
        wrappedText("Generado: ${dateTime(System.currentTimeMillis())}", smallPaint)
        y += 14f

        val resumen = faena.resumen
        val apertura = resumen.apertura
        section("Identificación y apertura")
        field("ID de faena", apertura.id.ifBlank { "Sin ID" })
        field("Centro de cultivo", apertura.centroCultivo)
        field("ID de centro", apertura.centroId)
        field("Fecha", apertura.fecha)
        field("Hora", apertura.hora)
        field("Buzo asignado", apertura.buzoAsignado)
        field("ID de buzo", apertura.buzoId)
        field("Supervisor a cargo", apertura.supervisorACargo)
        field("Estado de la faena", faena.estado.name)
        field("Condiciones verificadas en terreno", yesNo(apertura.condicionesListas))
        field("Embarcación lista", yesNo(apertura.embarcacionLista))
        field("Comunicaciones operativas", yesNo(apertura.comunicacionesOperativas))

        section("Chequeo médico y buzo")
        field("Edad del buzo", apertura.edadBuzo.toString())
        field("IMC", apertura.imcBuzo.toString())
        field("Examen preocupacional vigente", yesNo(apertura.examenPreocupacionalVigente))
        field("Vigencia del examen preocupacional", apertura.vigenciaExamenPreocupacional)
        field("Puntaje Calbuco", apertura.puntajeCalbuco?.toString() ?: "Sin registro")
        field("Test de esfuerzo vigente", yesNo(apertura.testEsfuerzoVigente))
        field("Vigencia del test de esfuerzo", apertura.vigenciaTestEsfuerzo)
        field("Buzo de emergencia disponible", yesNo(apertura.buzoEmergenciaDisponible))

        section("Meteorología marítima")
        val meteorologia = apertura.meteorologia
        if (meteorologia == null) {
            field("Registro", "No hay datos meteorológicos guardados en la apertura.")
        } else {
            field("Consultada", dateTime(meteorologia.consultadaEn))
            field("Hora del modelo", dateTime(meteorologia.horaModelo))
            field("Latitud del modelo", meteorologia.latitudModelo.toString())
            field("Longitud del modelo", meteorologia.longitudModelo.toString())
            field("Altura de ola (m)", meteorologia.alturaOla?.toString() ?: "Sin dato")
            field("Período de ola (s)", meteorologia.periodoOla?.toString() ?: "Sin dato")
            field("Dirección de ola (grados)", meteorologia.direccionOla?.toString() ?: "Sin dato")
            field("Temperatura superficial (°C)", meteorologia.temperaturaSuperficial?.toString() ?: "Sin dato")
        }

        section("Encuesta de salud")
        writeHealthSurvey(resumen.encuesta)

        section("Checklist de equipamiento")
        val checklist = resumen.checklist
        if (checklist == null) {
            field("Estado", "Sin registrar")
        } else {
            field("ID de faena", checklist.idFaena)
            field("Estado de sección", checklist.estado.texto)
            field("Cantidad de fotos de evidencia", checklist.fotosDeBuzosAsignados(apertura.buzoEmergencia?.id).size.toString())
            checklist.items.forEachIndexed { index, item ->
                field("Equipo ${index + 1}", item.titulo)
                field("ID", item.id)
                field("Descripción", item.descripcion)
                field("Estado", item.estado.name)
                field("Categoría", item.categoria.ifBlank { "Sin categoría" })
                field("Etiqueta", item.badge.ifBlank { "Sin etiqueta" })
                field("Notas", item.notas.ifBlank { "Sin notas" })
            }
            val fotosAsociadas = checklist.fotosAsociadasPorEquipo()
            val fotosReserva = checklist.fotosDelBuzoReserva(apertura.buzoEmergencia?.id)
            checklist.items.forEach { equipo ->
                fotosAsociadas[equipo.id]?.let { foto ->
                    evidencia("Equipo ${equipo.id} · Buzo técnico", foto, checklist.metadatosPorFoto[foto])
                }
                fotosReserva[equipo.id]?.let { foto ->
                    evidencia("Equipo ${equipo.id} · Buzo de reserva", foto, checklist.metadatosPorFoto[foto])
                }
            }
            val asociadas = fotosAsociadas.values + checklist.fotosReservaPorEquipo.orEmpty().values
            checklist.fotosEvidencia.filterNot { it in asociadas }.forEachIndexed { index, foto ->
                evidencia("Evidencia ${index + 1}", foto, checklist.metadatosPorFoto[foto])
            }
        }

        section("Análisis seguro de trabajo (AST)")
        val ast = resumen.ast
        if (ast == null) {
            field("Estado", "Sin registrar")
        } else {
            field("Estado de sección", ast.estado.texto)
            field("Tipología", ast.tipologia)
            field("Requiere un nuevo AST", yesNo(ast.requiereNuevoAst))
            field("Resultado", ast.resultado.texto)
            ast.respuestas.forEachIndexed { index, respuesta ->
                val pregunta = PREGUNTAS_AST.getOrNull(index)?.texto ?: "Pregunta ${index + 1}"
                field(pregunta, yesNo(respuesta))
            }
            ast.pasos.forEachIndexed { index, paso ->
                field("Paso ${index + 1} · tarea", paso.tarea)
                field("Peligro", paso.peligro)
                field("Medida de control", paso.control)
                field("Riesgo crítico", yesNo(paso.critico))
            }
        }

        section("Checklist de tareas")
        val tareas = resumen.tareas
        if (tareas == null) {
            field("Estado", "Sin registrar")
        } else {
            field("Estado de sección", tareas.estado.texto)
            tareas.items.forEachIndexed { index, tarea ->
                field("Tarea ${index + 1}", tarea.descripcion)
                field("Verificada", yesNo(tarea.verificada))
                field("Riesgos", tarea.riesgos ?: "Sin riesgos adicionales registrados")
            }
        }

        section("Inicio")
        faena.inicio?.let {
            field("Iniciado por", it.iniciadoPor)
            field("Fecha y hora de inicio", dateTime(it.iniciadoEn))
        } ?: field("Registro", "La faena no ha sido iniciada.")

        section("Decisión")
        faena.decision?.let {
            field("Decisión", it.decision.texto)
            field("Motivo", it.motivo.ifBlank { "Sin motivo" })
            field("Decidida por", it.decididoPor)
        } ?: field("Registro", "Sin decisión registrada.")

        section("Cierre")
        faena.cierre?.let { cierre ->
            field("Duración (minutos)", cierre.duracionMinutos.toString())
            field("Observaciones", cierre.observaciones.ifBlank { "Sin observaciones" })
            field("Revisión de salida", yesNo(cierre.revisionSalida))
            field("Cerrado por", cierre.cerradoPor.ifBlank { "Sin dato" })
            field(
                "Fecha y hora de cierre",
                cierre.cerradoEn.takeIf { it > 0L }?.let(::dateTime) ?: "Sin dato"
            )
            cierre.saludSalida?.let {
                field("Encuesta de salud de salida", "Registrada")
                writeHealthSurvey(it)
            }
            cierre.mediciones?.let { mediciones ->
                field("Mediciones de inmersión", "Registradas (${mediciones.origen.texto})")
                field("Tiempo de fondo (minutos)", mediciones.tiempoFondoMinutos.toString())
                field("Profundidad máxima (m)", mediciones.profundidadMaximaMetros.toString())
                field("Descenso máximo (m/min)", mediciones.descensoMaximo.toString())
                field("Ascenso máximo (m/min)", mediciones.ascensoMaximo.toString())
                field("Alertas de medición", mediciones.alertas.joinToString().ifBlank { "Ninguna" })
            }
        } ?: field("Registro", "Sin cierre registrado.")

        if (faena.intentosBloqueados.isNotEmpty()) {
            section("Intentos bloqueados")
            faena.intentosBloqueados.forEachIndexed { index, intento ->
                field("Intento ${index + 1} · responsable", intento.responsable)
                field("Fecha y hora", dateTime(intento.fecha))
                field("Acción", intento.accion)
                field("Motivo", intento.motivo)
            }
        }

        finishPage()
    }

    private fun evidencia(etiqueta: String, foto: String, metadata: MetadatosFoto?) {
        field(etiqueta, foto)
        metadata?.let {
            field("Capturada por", it.capturadaPor ?: "Sin dato")
            field("Capturada", it.capturadaEn?.let(::dateTime) ?: "Sin dato")
        }
    }

    private fun writeHealthSurvey(encuesta: EncuestaSalud?) {
        if (encuesta == null) {
            field("Registro", "Sin encuesta de salud registrada.")
            return
        }
        field("Estado de sección", encuesta.estado.texto)
        field("Nivel", encuesta.nivel.texto)
        field("Presión sistólica", encuesta.sistolica.toString())
        field("Presión diastólica", encuesta.diastolica.toString())
        field("Saturación", "${encuesta.saturacion}%")
        encuesta.respuestas.forEach { (pregunta, respuesta) ->
            field(pregunta, yesNo(respuesta))
        }
        field("Alertas", encuesta.alertasEncuesta.joinToString().ifBlank { "Ninguna" })
    }

    private fun section(title: String) {
        ensureSpace(32f)
        y += 8f
        canvas.drawText(title, margin, y, sectionPaint)
        y += 19f
    }

    private fun field(label: String, value: String) {
        wrappedText("$label: ${value.ifBlank { "Sin dato" }}", bodyPaint)
    }

    private fun wrappedText(text: String, paint: Paint) {
        val maxWidth = pageWidth - margin * 2
        text.split('\n').forEach { rawLine ->
            var remaining = rawLine
            if (remaining.isEmpty()) {
                drawLine("", paint)
            } else {
                while (remaining.isNotEmpty()) {
                    val count = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                    var end = count
                    if (count < remaining.length) {
                        val space = remaining.lastIndexOf(' ', count - 1)
                        if (space > 0) end = space
                    }
                    drawLine(remaining.substring(0, end).trimEnd(), paint)
                    remaining = remaining.substring(end).trimStart()
                }
            }
        }
    }

    private fun drawLine(text: String, paint: Paint) {
        val leading = paint.textSize * 1.45f
        ensureSpace(leading)
        canvas.drawText(text, margin, y, paint)
        y += leading
    }

    private fun ensureSpace(required: Float) {
        if (y + required > contentBottom) {
            nextPage()
        }
    }

    private fun startPage() {
        pageNumber++
        page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        canvas = page.canvas
        y = margin + 18f
        if (pageNumber > 1) {
            canvas.drawText("Informe de Faena - AquaFlow", margin, y, smallPaint)
            y += 26f
        }
    }

    private fun nextPage() {
        finishPage()
        startPage()
    }

    private fun finishPage() {
        canvas.drawText("Página $pageNumber", margin, pageHeight - margin, smallPaint)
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
