package com.duoc.aquaflow.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.aquaflow.data.repository.BorradoresApertura
import com.duoc.aquaflow.data.repository.ConsultaAperturas
import com.duoc.aquaflow.data.repository.RegistroFaena
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.duoc.aquaflow.domain.Reglas
import com.duoc.aquaflow.model.BuzoEjemplo
import com.duoc.aquaflow.model.BuzosEjemplo
import com.duoc.aquaflow.model.EstadoSeccion
import com.duoc.aquaflow.model.ChecklistFaena
import com.duoc.aquaflow.model.CondicionesMaritimas
import com.duoc.aquaflow.model.EncuestaSalud
import com.duoc.aquaflow.model.FaenaGuardada
import com.duoc.aquaflow.model.FormularioAst
import com.duoc.aquaflow.model.PreChequeo
import com.duoc.aquaflow.model.RegistroDecision
import com.duoc.aquaflow.model.Rol
import com.duoc.aquaflow.model.Usuario
import com.duoc.aquaflow.model.calcularEstadoDiarioBuzo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

data class FaenaUiState(
    val apertura: PreChequeo = PreChequeo(),
    val aperturaConfirmada: Boolean = false,
    val checklist: ChecklistFaena? = null,
    val ast: FormularioAst? = null,
    val tareas: com.duoc.aquaflow.model.ChecklistTareas? = null,
    val encuesta: EncuestaSalud? = null,
    val decision: RegistroDecision? = null,
    val error: String? = null,
    val ocupado: Boolean = false,
    val mensaje: String? = null,
    val revisionFormularios: Int = 0,
    val imcTexto: String? = null,
    val faenasRegistradas: List<FaenaGuardada> = emptyList(),
    val faenasCargando: Boolean = false,
    val faenasError: String? = null
)

// Borrador compartido por las pantallas del grafo "faena".
// `registro` guarda cada sección en Room apenas se completa; con null (pruebas) solo vive en memoria.
class FaenaViewModel(
    private val borradores: BorradoresApertura,
    private val registro: RegistroFaena? = null,
    private val persistenciaHabilitada: Boolean = true,
    private val confirmarEnServidor: (suspend (PreChequeo) -> Unit)? = null,
    private val consultaAperturas: ConsultaAperturas? = null
) : ViewModel() {
    private val _ui = MutableStateFlow(FaenaUiState())
    val ui: StateFlow<FaenaUiState> = _ui.asStateFlow()
    private var usuarioActual: Usuario? = null
    private var usuarioObservado: Usuario? = null
    private var observacionFaenas: Job? = null

    fun iniciar(usuario: Usuario, aperturaId: String? = null) {
        if (usuario.rol != Rol.SUPERVISOR) return
        usuarioActual = usuario
        observarFaenas(usuario)
        if (aperturaId != null) {
            if (_ui.value.apertura.id != aperturaId) cargarFaena(aperturaId)
            return
        }
        if (_ui.value.apertura.id.isNotEmpty()) return
        val ahora = Date()
        _ui.value = FaenaUiState(
            apertura = PreChequeo(
                id = UUID.randomUUID().toString(),
                fecha = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(ahora),
                hora = SimpleDateFormat("HH:mm", Locale.ROOT).format(ahora),
                supervisorACargo = usuario.nombre.ifBlank { "supervisor" },
                edadBuzo = 0,
                imcBuzo = 0.0,
                examenPreocupacionalVigente = null,
                vigenciaExamenPreocupacional = "",
                puntajeCalbuco = null,
                testEsfuerzoVigente = null,
                vigenciaTestEsfuerzo = "",
                buzoEmergenciaDisponible = null
            ),
            faenasRegistradas = _ui.value.faenasRegistradas,
            faenasCargando = _ui.value.faenasCargando,
            faenasError = _ui.value.faenasError
        )
    }

    private fun observarFaenas(usuario: Usuario) {
        val consulta = consultaAperturas ?: return
        if (usuarioObservado == usuario) return
        usuarioObservado = usuario
        observacionFaenas?.cancel()
        _ui.update {
            it.copy(faenasRegistradas = emptyList(), faenasCargando = true, faenasError = null)
        }
        observacionFaenas = viewModelScope.launch {
            flow { emitAll(consulta.observarFaenas(usuario)) }
                .catch { error ->
                    _ui.update {
                        it.copy(
                            faenasCargando = false,
                            faenasError = "No se pudo consultar el historial diario de inmersiones: ${error.localizedMessage.orEmpty()}"
                        )
                    }
                }
                .collect { faenas ->
                    _ui.update {
                        it.copy(faenasRegistradas = faenas, faenasCargando = false, faenasError = null)
                    }
                }
        }
    }

    private fun conservarDatosDiarios(nuevo: FaenaUiState) = nuevo.copy(
        faenasRegistradas = _ui.value.faenasRegistradas,
        faenasCargando = _ui.value.faenasCargando,
        faenasError = _ui.value.faenasError
    )

    fun cargarFaena(id: String) {
        if (_ui.value.ocupado) return
        _ui.update { it.copy(ocupado = true, error = null, mensaje = null) }
        viewModelScope.launch {
            try {
                val guardada = borradores.recuperarFaenaPorId(id)
                _ui.value = if (guardada == null) {
                    _ui.value.copy(ocupado = false, error = "No se encontró el borrador.")
                } else {
                    conservarDatosDiarios(FaenaUiState(
                        apertura = guardada.resumen.apertura,
                        aperturaConfirmada = Reglas.errorApertura(guardada.resumen.apertura) == null,
                        checklist = guardada.resumen.checklist,
                        ast = guardada.resumen.ast, tareas = guardada.resumen.tareas,
                        encuesta = guardada.resumen.encuesta,
                        decision = guardada.decision,
                        mensaje = "Borrador cargado para editar."
                    ))
                }
            } catch (e: Exception) {
                _ui.update { it.copy(ocupado = false, error = "Error al cargar borrador: ${e.localizedMessage}") }
            } finally {
                _ui.update { it.copy(ocupado = false) }
            }
        }
    }

    fun actualizar(apertura: PreChequeo) = _ui.update { actualizar(it, apertura) }

    fun editarImc(texto: String) {
        if (!texto.matches(Regex("[0-9]{0,3}([.,][0-9]{0,2})?"))) return
        _ui.update { actual ->
            if (actual.ocupado || actual.decision != null) return@update actual
            val valor = texto.replace(',', '.').toDoubleOrNull() ?: 0.0
            actualizar(actual, actual.apertura.copy(imcBuzo = valor)).copy(imcTexto = texto)
        }
    }

    fun registrarMeteorologia(id: String, centroId: String, condiciones: CondicionesMaritimas) = _ui.update {
        if (id.isBlank() || it.apertura.id != id || it.apertura.centroId != centroId || it.decision != null) it
        else it.copy(apertura = it.apertura.copy(meteorologia = condiciones))
    }

    private fun actualizar(actual: FaenaUiState, apertura: PreChequeo): FaenaUiState {
        if (actual.ocupado || actual.decision != null) return actual
        // La identidad pertenece a la sesión; el formulario no puede reasignar el propietario.
        val nueva = apertura.copy(
            id = actual.apertura.id,
            supervisorACargo = actual.apertura.supervisorACargo,
            meteorologia = actual.apertura.meteorologia.takeIf { apertura.centroId == actual.apertura.centroId }
        )
        return if (nueva == actual.apertura) actual else actual.copy(
            apertura = nueva,
            aperturaConfirmada = false,
            checklist = null,
            encuesta = null,
            ast = null, tareas = null,
            decision = null,
            error = null,
            mensaje = null,
            imcTexto = actual.imcTexto.takeIf { nueva.imcBuzo == actual.apertura.imcBuzo && nueva.buzoId == actual.apertura.buzoId },
            revisionFormularios = actual.revisionFormularios + if (actual.aperturaConfirmada) 1 else 0
        )
    }

    fun confirmarApertura(): Boolean {
        val actual = completarFechaHora(_ui.value.apertura)
        val limpia = actual.copy(
            centroCultivo = actual.centroCultivo.trim(),
            fecha = actual.fecha.trim(),
            hora = actual.hora.trim(),
            buzoAsignado = actual.buzoAsignado.trim(),
            supervisorACargo = actual.supervisorACargo.trim()
        )
        val error = Reglas.errorApertura(limpia)
        _ui.update {
            it.copy(apertura = limpia, aperturaConfirmada = error == null, error = error)
        }
        return error == null
    }

    fun registrarBloqueo(accion: String, motivo: String) {
        val estado = _ui.value
        if (!persistenciaHabilitada || estado.ocupado || estado.apertura.id.isBlank()) return
        _ui.update { it.copy(ocupado = true, error = null, mensaje = null) }
        viewModelScope.launch {
            try {
                val apertura = estado.apertura
                borradores.registrarBloqueo(apertura, com.duoc.aquaflow.model.IntentoBloqueado(
                    apertura.supervisorACargo, System.currentTimeMillis(), motivo, accion
                ))
                _ui.update { it.copy(mensaje = "Intento registrado en la bitácora.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(error = "No se pudo registrar el bloqueo. ${e.localizedMessage.orEmpty()}") }
            } finally {
                _ui.update { it.copy(ocupado = false) }
            }
        }
    }

    // Un borrador puede estar incompleto. Para avanzar sí se valida todo.
    fun guardarApertura(continuar: Boolean = false, alGuardar: () -> Unit = {}) {
        if (_ui.value.ocupado || _ui.value.apertura.id.isBlank()) return
        if (_ui.value.decision != null) {
            _ui.update { it.copy(error = "La faena ya fue decidida. Consulta su historial o inicia otra.") }
            return
        }
        val apertura = completarFechaHora(_ui.value.apertura)
        _ui.update { it.copy(apertura = apertura) }
        if (continuar && !confirmarApertura()) {
            Reglas.bloqueoTestEsfuerzo(_ui.value.apertura)?.let { registrarBloqueo("Confirmar apertura", it) }
            return
        }
        _ui.update { it.copy(ocupado = true, error = null, mensaje = null) }
        viewModelScope.launch {
            var guardadaLocalmente = false
            try {
                val confirmacion = _ui.value.apertura
                if (continuar) {
                    val errorLimite = validarLimiteDiario(confirmacion)
                    if (errorLimite != null) {
                        _ui.update { it.copy(error = errorLimite) }
                        return@launch
                    }
                }
                if (!persistenciaHabilitada) {
                    _ui.update {
                        it.copy(
                            error = null,
                            mensaje = "Modo demo: los datos se mantienen durante esta sesión."
                        )
                    }
                    alGuardar()
                    return@launch
                }
                borradores.guardar(confirmacion)
                guardadaLocalmente = true
                val remota = confirmarEnServidor?.takeIf { continuar }
                remota?.invoke(confirmacion)
                val mensaje = if (remota == null) "Apertura guardada en el dispositivo."
                else "Apertura confirmada en el servidor."
                _ui.update { it.copy(mensaje = mensaje) }
                alGuardar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val detalle = e.localizedMessage?.ifBlank { null } ?: e.javaClass.simpleName
                val error = if (guardadaLocalmente && continuar && confirmarEnServidor != null) {
                    "Copia guardada en el dispositivo. No se confirmó en el servidor: $detalle"
                } else {
                    "No se pudo guardar la apertura: $detalle"
                }
                _ui.update { it.copy(error = error) }
            } finally {
                _ui.update { it.copy(ocupado = false) }
            }
        }
    }

    private suspend fun validarLimiteDiario(apertura: PreChequeo): String? {
        if (apertura.buzoId.isBlank() || apertura.buzoId == "LEGACY-BUZO") return null
        val faenas = consultaAperturas?.let { consulta ->
            val usuario = usuarioActual
                ?: throw IllegalStateException("No se pudo validar el límite diario sin una sesión activa.")
            consulta.observarFaenas(usuario).first().also { actualizadas ->
                _ui.update {
                    it.copy(faenasRegistradas = actualizadas, faenasCargando = false, faenasError = null)
                }
            }
        } ?: _ui.value.faenasRegistradas
        val buzo = BuzosEjemplo.todos.firstOrNull { it.id == apertura.buzoId }
            ?: BuzoEjemplo(apertura.buzoId, apertura.buzoAsignado, apertura.categoria)
        val estado = calcularEstadoDiarioBuzo(
            buzo = buzo,
            fecha = apertura.fecha,
            faenas = faenas,
            aperturaActualId = apertura.id
        )
        return if (estado.bloqueado) {
            "Este buzo ya alcanzó el límite diario para el día ${apertura.fecha}: ${estado.motivoBloqueo}. No puede realizar más inmersiones según su categoría."
        } else {
            null
        }
    }

    fun recuperarApertura() {
        val actual = _ui.value
        if (actual.ocupado || actual.apertura.id.isBlank()) return
        _ui.update { it.copy(ocupado = true, error = null, mensaje = null) }
        viewModelScope.launch {
            try {
                val guardada = borradores.recuperarFaena(actual.apertura.supervisorACargo)
                _ui.value = if (guardada == null) {
                    actual.copy(mensaje = "No tienes aperturas guardadas.")
                } else {
                    val nuevoId = if (actual.decision != null) UUID.randomUUID().toString() else actual.apertura.id
                    val ahora = Date()
                    val fechaActual = actual.apertura.fecha.ifBlank {
                        SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(ahora)
                    }
                    val horaActual = actual.apertura.hora.ifBlank {
                        SimpleDateFormat("HH:mm", Locale.ROOT).format(ahora)
                    }
                    val aperturaReutilizada = guardada.resumen.apertura.copy(
                        id = nuevoId,
                        fecha = fechaActual,
                        hora = horaActual,
                        supervisorACargo = actual.apertura.supervisorACargo
                    )
                    conservarDatosDiarios(FaenaUiState(
                        apertura = aperturaReutilizada,
                        checklist = guardada.resumen.checklist,
                        ast = guardada.resumen.ast,
                        tareas = guardada.resumen.tareas,
                        encuesta = guardada.resumen.encuesta,
                        decision = null,
                        imcTexto = aperturaReutilizada.imcBuzo.takeIf { it > 0 }?.toString(),
                        revisionFormularios = actual.revisionFormularios + 1,
                        mensaje = "Datos de la última apertura cargados. Puedes editarlos y continuar."
                    ))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val detalle = e.localizedMessage?.ifBlank { null } ?: e.javaClass.simpleName
                _ui.update { it.copy(error = "No se pudo recuperar la apertura: $detalle") }
            } finally {
                _ui.update { it.copy(ocupado = false) }
            }
        }
    }

    fun actualizarAperturaDesdeResumen(apertura: PreChequeo, alGuardar: () -> Unit) {
        val estado = _ui.value
        val anterior = estado.apertura
        if (estado.ocupado || estado.decision != null || anterior.id.isBlank()) return
        if (apertura.id != anterior.id || apertura.centroId != anterior.centroId || apertura.buzoId != anterior.buzoId) return
        val nueva = apertura.copy(supervisorACargo = anterior.supervisorACargo)
        val error = Reglas.errorApertura(nueva)
        if (error != null) {
            _ui.update { it.copy(error = error) }
            return
        }
        _ui.update { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            try {
                if (persistenciaHabilitada) borradores.actualizarAperturaDesdeResumen(nueva)
                _ui.update { it.copy(apertura = nueva, aperturaConfirmada = true, imcTexto = null) }
                alGuardar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(error = "No se pudo guardar la apertura. ${e.localizedMessage.orEmpty()}") }
            } finally {
                _ui.update { it.copy(ocupado = false) }
            }
        }
    }

    fun limpiarError() {
        _ui.update { it.copy(error = null, mensaje = null) }
    }

    fun registrarChecklist(checklist: ChecklistFaena, desdeResumen: Boolean = false, alGuardar: () -> Unit = {}): Boolean {
        if (!puedeRegistrar()) return false
        val criticos = checklist.items.filter { it.estado == com.duoc.aquaflow.model.EstadoEquipo.NO_CUMPLE }
        if (criticos.isNotEmpty()) {
            registrarBloqueo("Continuar desde checklist", "Equipo crítico sin conformidad: ${criticos.joinToString { it.titulo }}.")
            return false
        }
        val reserva = _ui.value.apertura.buzoEmergencia
        if (reserva != null && !com.duoc.aquaflow.domain.ReglasSecciones.checklistCompletable(checklist, reserva.id)) {
            _ui.update { it.copy(error = "Completa las evidencias del buzo técnico y del buzo de reserva.") }
            return false
        }
        return registrarSeccion("el checklist", desdeResumen, alGuardar, { it.copy(checklist = checklist) }) { r, id -> r.guardarChecklist(id, checklist) }
    }

    fun registrarEncuesta(encuesta: EncuestaSalud, desdeResumen: Boolean = false, alGuardar: () -> Unit = {}): Boolean {
        if (!puedeRegistrar()) return false
        val reserva = _ui.value.apertura.buzoEmergencia
        if (reserva != null && com.duoc.aquaflow.domain.ReglasSecciones.encuesta(encuesta, reserva.id) != EstadoSeccion.COMPLETA) {
            _ui.update { it.copy(error = "Completa la encuesta de salud de ambos buzos.") }
            return false
        }
        return registrarSeccion("la encuesta de salud", desdeResumen, alGuardar, { it.copy(encuesta = encuesta) }) { r, id -> r.guardarEncuesta(id, encuesta) }
    }

    fun registrarAst(ast: FormularioAst, desdeResumen: Boolean = false, alGuardar: () -> Unit = {}): Boolean {
        if (!puedeRegistrar()) return false
        return registrarSeccion("el AST", desdeResumen, alGuardar, { it.copy(ast = ast) }) { r, id -> r.guardarAst(id, ast) }
    }

    fun registrarTareas(tareas: com.duoc.aquaflow.model.ChecklistTareas, desdeResumen: Boolean = false, alGuardar: () -> Unit = {}): Boolean {
        if (!puedeRegistrar()) return false
        return registrarSeccion("el checklist de tareas", desdeResumen, alGuardar, { it.copy(tareas = tareas) }) { r, id -> r.guardarTareas(id, tareas) }
    }

    fun guardarBorradorTareas(tareas: com.duoc.aquaflow.model.ChecklistTareas, alGuardar: () -> Unit = {}) {
        if (!puedeGuardarBorrador()) return
        val borrador = tareas.copy(estado = EstadoSeccion.BORRADOR)
        _ui.update { it.copy(tareas = borrador) }
        persistir("el borrador de tareas", alGuardar) { r, id -> r.guardarTareas(id, borrador) }
    }

    fun guardarBorradorChecklist(checklist: ChecklistFaena, alGuardar: () -> Unit = {}) {
        if (!puedeGuardarBorrador()) return
        val borrador = checklist.copy(estado = EstadoSeccion.BORRADOR)
        _ui.update { it.copy(checklist = borrador) }
        persistir("el borrador del checklist", alGuardar) { r, id -> r.guardarChecklist(id, borrador) }
    }

    fun guardarBorradorEncuesta(encuesta: EncuestaSalud, alGuardar: () -> Unit = {}) {
        if (!puedeGuardarBorrador()) return
        val borrador = encuesta.copy(estado = EstadoSeccion.BORRADOR)
        _ui.update { it.copy(encuesta = borrador) }
        persistir("el borrador de salud", alGuardar) { r, id -> r.guardarEncuesta(id, borrador) }
    }

    fun guardarBorradorAst(ast: FormularioAst, alGuardar: () -> Unit = {}) {
        if (!puedeGuardarBorrador()) return
        val borrador = ast.copy(estado = EstadoSeccion.BORRADOR)
        _ui.update { it.copy(ast = borrador) }
        persistir("el borrador del AST", alGuardar) { r, id -> r.guardarAst(id, borrador) }
    }

    private fun puedeGuardarBorrador() =
        _ui.value.apertura.id.isNotBlank() && !_ui.value.ocupado && _ui.value.decision == null

    // El flujo del supervisor registra antecedentes. Las decisiones se toman desde el detalle de jefatura.
    private fun puedeRegistrar() = _ui.value.aperturaConfirmada && !_ui.value.ocupado && _ui.value.decision == null

    private fun registrarSeccion(
        nombre: String,
        desdeResumen: Boolean,
        alGuardar: () -> Unit,
        actualizar: (FaenaUiState) -> FaenaUiState,
        guardar: suspend (RegistroFaena, String) -> Unit
    ): Boolean {
        if (!desdeResumen) _ui.update(actualizar)
        return persistir(nombre, {
            if (desdeResumen) {
                _ui.update { actualizar(it).copy(revisionFormularios = it.revisionFormularios + 1) }
            }
            alGuardar()
        }, guardar)
    }

    private fun persistir(que: String, alGuardar: () -> Unit, accion: suspend (RegistroFaena, String) -> Unit): Boolean {
        if (!persistenciaHabilitada) {
            _ui.update {
                it.copy(
                    ocupado = false,
                    error = null,
                    mensaje = "Modo demo: los datos se mantienen durante esta sesión."
                )
            }
            alGuardar()
            return true
        }
        val r = registro
        if (r == null) { alGuardar(); return true }
        val id = _ui.value.apertura.id
        _ui.update { it.copy(ocupado = true, error = null) }
        viewModelScope.launch {
            try {
                val aperturaActual = _ui.value.apertura
                if (aperturaActual.id.isNotBlank() && aperturaActual.supervisorACargo.isNotBlank()) {
                    borradores.guardar(aperturaActual)
                }
                accion(r, id)
                _ui.update { it.copy(ocupado = false, mensaje = "Guardado en el dispositivo.") }
                alGuardar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update { it.copy(error = "No se pudo guardar $que. ${e.localizedMessage.orEmpty()} Intenta nuevamente.") }
            } finally {
                _ui.update { it.copy(ocupado = false) }
            }
        }
        return true
    }

    private fun completarFechaHora(apertura: PreChequeo): PreChequeo {
        if (apertura.fecha.isNotBlank() && apertura.hora.isNotBlank()) return apertura
        val ahora = Date()
        return apertura.copy(
            fecha = apertura.fecha.ifBlank { SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(ahora) },
            hora = apertura.hora.ifBlank { SimpleDateFormat("HH:mm", Locale.ROOT).format(ahora) }
        )
    }
}
