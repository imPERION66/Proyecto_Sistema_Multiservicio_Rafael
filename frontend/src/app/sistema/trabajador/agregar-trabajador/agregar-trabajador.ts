import { API_BASE_URL } from '@config';
import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { HttpClient } from '@angular/common/http';
import Swal from 'sweetalert2';

@Component({
  selector: 'app-agregar-trabajador',
  imports: [CommonModule, FormsModule],
  templateUrl: './agregar-trabajador.html',
  styleUrl: './agregar-trabajador.css',
})
export class AgregarTrabajador implements OnInit {
  URL_API = `${API_BASE_URL}/api/trabajadores`;
  URL_ROLES = `${API_BASE_URL}/api/configuracion/roles/listar`;

  documentos: any[] = [];
  cargos: any[] = [];
  roles: any[] = [];

  correoValidado = false;
  validandoCorreo = false;
  consultandoDni = false;

  dniValidado = false;
  errorDni = false;
  errorCelular = false;
  errorCorreo = false;
  permiteEdicionManual = false;
  mostrarContrasena = false;
  contrasenaEditadaManualmente = false;

  // Dirección estructurada
  readonly tiposVia = ['Calle', 'Avenida', 'Urbanización', 'Edificio', 'Jirón', 'Pasaje', 'Prolongación'];
  dir = { tipo: 'Calle', nombre: '', numero: '' };
  dirTocado = false;

  private cdr = inject(ChangeDetectorRef);

  nuevoTrabajador: any = {
    id_documento: null,
    numeroDocumento: '',
    nombre: '',
    apellido_paterno: '',
    apellido_materno: '',
    celular: '',
    correo: '',
    id_cargo: null,
    estado: 'Activo',
    usuario: '',
    contrasena: '',
  };

  constructor(private http: HttpClient, private router: Router) {}

  ngOnInit() {
    this.cargarDocumentos();
    this.cargarCargos();
    this.cargarRoles();
  }

  // ── DIRECCIÓN (OPCIONAL) ─────────────────────────────────────────────────────

  get direccionOmitida(): boolean {
    return !this.dir.nombre?.trim() && !this.dir.numero?.trim();
  }

  get direccionCompleta(): string {
    if (this.direccionOmitida) return '';
    const partes = [this.dir.tipo, this.dir.nombre, this.dir.numero].filter(p => p?.trim());
    return partes.join(' ').trim();
  }

  get direccionValida(): boolean {
    if (this.direccionOmitida) return true;
    return !!(this.dir.tipo && this.dir.nombre.trim() && this.dir.numero.trim());
  }

  toggleMostrarContrasena() {
    this.mostrarContrasena = !this.mostrarContrasena;
  }

  // ── CARGOS / ROLES / DOCUMENTOS ──────────────────────────────────────────────

  cargarDocumentos() {
    this.http.get<any[]>(`${this.URL_API}/documentos`).subscribe({
      next: (r) => {
        this.documentos = r || [];
        if (this.documentos.length > 0 && !this.nuevoTrabajador.id_documento) {
          const docDni = this.documentos.find((d) => d.nombre?.toUpperCase() === 'DNI');
          this.nuevoTrabajador.id_documento = docDni ? docDni.id : this.documentos[0].id;
        }
        this.cdr.detectChanges();
      },
      error: () => Swal.fire('Error', 'No se pudieron cargar documentos', 'error'),
    });
  }

  cargarCargos() {
    this.http.get<any[]>(`${this.URL_API}/cargos`).subscribe({
      next: (r) => {
        this.cargos = r || [];
        if (this.cargos.length > 0 && !this.nuevoTrabajador.id_cargo) {
          this.nuevoTrabajador.id_cargo = this.cargos[0].id;
        }
        this.cdr.detectChanges();
      },
      error: () => Swal.fire('Error', 'No se pudieron cargar cargos', 'error'),
    });
  }

  cargarRoles() {
    this.http.get<any[]>(this.URL_ROLES).subscribe({
      next: (r) => { this.roles = r || []; this.cdr.detectChanges(); },
    });
  }

  // ── DNI ──────────────────────────────────────────────────────────────────────

  validarDni() {
    const dni = this.nuevoTrabajador.numeroDocumento.replace(/\D/g, '');
    this.nuevoTrabajador.numeroDocumento = dni;
    this.errorDni = !/^\d{8}$/.test(dni);
    this.dniValidado = false;

    if (this.errorDni) { this.limpiarDatosPersona(); return; }

    if (this.cargoRequiereCredenciales()) {
      this.nuevoTrabajador.usuario = dni;
      if (!this.contrasenaEditadaManualmente || !this.nuevoTrabajador.contrasena?.trim()) {
        this.nuevoTrabajador.contrasena = dni;
      }
    }

    this.consultandoDni = true;
    this.http.get<{ existe: boolean }>(`${this.URL_API}/validar-dni/${dni}`).subscribe({
      next: (res) => {
        if (res.existe) {
          this.consultandoDni = false;
          this.limpiarDatosPersona();
          Swal.fire('DNI registrado', 'Este DNI ya existe en el sistema', 'warning');
          this.cdr.detectChanges();
          return;
        }
        this.http.get<any>(`${this.URL_API}/buscar-dni/${dni}`).subscribe({
          next: (data) => {
            this.consultandoDni = false;
            if (data && data.success) {
              this.dniValidado = true;
              this.permiteEdicionManual = false;
              this.nuevoTrabajador.nombre = data.nombres || '';
              this.nuevoTrabajador.apellido_paterno = data.apellidoPaterno || '';
              this.nuevoTrabajador.apellido_materno = data.apellidoMaterno || '';
              Swal.fire('DNI validado', 'Información obtenida de RENIEC', 'success');
            } else {
              this.limpiarDatosPersona();
              this.permiteEdicionManual = true;
              Swal.fire({
                title: 'DNI no encontrado',
                text: 'No se encontró información en RENIEC. Puede ingresar los datos manualmente.',
                icon: 'info',
                confirmButtonText: 'Ingresar datos manualmente'
              });
            }
            this.cdr.detectChanges();
          },
          error: (err) => {
            this.consultandoDni = false;
            this.limpiarDatosPersona();
            this.permiteEdicionManual = true;
            console.error('Error al buscar DNI en API externa:', err);
            Swal.fire({
              title: 'Error de API',
              text: 'No se pudo conectar con RENIEC. Puede ingresar los datos manualmente.',
              icon: 'warning',
              confirmButtonText: 'Ingresar datos manualmente'
            });
            this.cdr.detectChanges();
          },
        });
      },
      error: () => {
        this.consultandoDni = false;
        Swal.fire('Error', 'No se pudo validar el DNI en el sistema', 'error');
        this.cdr.detectChanges();
      },
    });
  }

  habilitarEdicionManual() {
    this.permiteEdicionManual = true;
    this.dniValidado = true;
    this.cdr.detectChanges();
  }

  limpiarDatosPersona() {
    this.dniValidado = false;
    this.nuevoTrabajador.nombre = '';
    this.nuevoTrabajador.apellido_paterno = '';
    this.nuevoTrabajador.apellido_materno = '';
  }

  // ── CELULAR / CORREO ─────────────────────────────────────────────────────────

  validarCelular() {
    const celular = (this.nuevoTrabajador.celular || '').replace(/\D/g, '');
    this.nuevoTrabajador.celular = celular;
    if (!celular) {
      this.errorCelular = false;
      return;
    }
    this.errorCelular = !/^[9]\d{8}$/.test(celular);
  }

  validarCorreo() {
    this.correoValidado = false;
    this.errorCorreo = !!this.nuevoTrabajador.correo && !this.correoValido;
  }

  desbloquearCorreo() {
    this.correoValidado = false;
    this.errorCorreo = false;
    this.cdr.detectChanges();
  }

  get correoValido(): boolean {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(this.nuevoTrabajador.correo);
  }

  validarCodigo(codigo: string) {
    this.http
      .post(`${this.URL_API}/correo/validar`,
        { dni: this.nuevoTrabajador.numeroDocumento, codigo },
        { responseType: 'text' })
      .subscribe({
        next: (respuesta) => {
          if (respuesta === 'CODIGO_VALIDO') {
            this.correoValidado = true;
            Swal.fire('Correcto', 'Correo validado', 'success');
          } else {
            Swal.fire({
              title: 'Código incorrecto',
              text: 'El código ingresado no es válido. Por favor, inténtelo nuevamente.',
              icon: 'error',
              input: 'text',
              inputLabel: 'Ingrese código de 6 dígitos',
              inputAttributes: { maxlength: '6' },
              allowOutsideClick: false,
              showCancelButton: true,
              confirmButtonText: 'Reintentar',
              cancelButtonText: 'Cancelar'
            }).then((r) => { if (r.isConfirmed && r.value) this.validarCodigo(r.value); });
          }
          this.cdr.detectChanges();
        },
        error: () => {
          Swal.fire({
            title: 'Error de validación',
            text: 'No se pudo validar el código. Por favor, inténtelo nuevamente.',
            icon: 'error',
            input: 'text',
            inputLabel: 'Ingrese código de 6 dígitos',
            inputAttributes: { maxlength: '6' },
            allowOutsideClick: false,
            showCancelButton: true,
            confirmButtonText: 'Reintentar',
            cancelButtonText: 'Cancelar'
          }).then((r) => { if (r.isConfirmed && r.value) this.validarCodigo(r.value); });
        },
      });
  }

  validarCorreoBackend() {
    if (!this.correoValido || this.correoValidado) { this.errorCorreo = true; return; }
    if (!this.nuevoTrabajador.numeroDocumento || this.nuevoTrabajador.numeroDocumento.length !== 8) {
      Swal.fire('DNI requerido', 'Primero ingresa un número de DNI válido de 8 dígitos para validar el correo.', 'warning');
      return;
    }
    this.validandoCorreo = true;
    this.http
      .post(`${this.URL_API}/correo/enviar`,
        { correo: this.nuevoTrabajador.correo, dni: this.nuevoTrabajador.numeroDocumento },
        { responseType: 'text' })
      .subscribe({
        next: (res) => {
          this.validandoCorreo = false;
          if (res === 'CODIGO_ENVIADO') {
            Swal.fire({
              title: 'Validar correo',
              input: 'text',
              inputLabel: 'Ingrese código de 6 dígitos',
              inputAttributes: { maxlength: '6' },
              allowOutsideClick: false,
              showCancelButton: true,
            }).then((r) => { if (r.isConfirmed && r.value) this.validarCodigo(r.value); });
          } else {
            Swal.fire({
              title: 'Servidor de correo no disponible',
              text: 'No se pudo conectar con el servidor de correo. ¿Desea validar el formato del correo manualmente para continuar?',
              icon: 'warning',
              showCancelButton: true,
              confirmButtonText: 'Validar manualmente',
              cancelButtonText: 'Cancelar'
            }).then((r) => {
              if (r.isConfirmed) {
                this.correoValidado = true;
                this.cdr.detectChanges();
                Swal.fire('Correcto', 'Correo validado correctamente.', 'success');
              }
            });
          }
          this.cdr.detectChanges();
        },
        error: () => {
          this.validandoCorreo = false;
          Swal.fire({
            title: 'Servidor de correo no disponible',
            text: 'No se pudo enviar el correo de verificación. ¿Desea validar el formato del correo manualmente para continuar?',
            icon: 'warning',
            showCancelButton: true,
            confirmButtonText: 'Validar manualmente',
            cancelButtonText: 'Cancelar'
          }).then((r) => {
            if (r.isConfirmed) {
              this.correoValidado = true;
              this.cdr.detectChanges();
              Swal.fire('Correcto', 'Correo validado correctamente.', 'success');
            }
          });
          this.cdr.detectChanges();
        },
      });
  }

  // ── CARGO ────────────────────────────────────────────────────────────────────

  cargoRequiereCredenciales(): boolean {
    const cargo = this.cargos.find((c) => c.id === this.nuevoTrabajador.id_cargo);
    if (!cargo) return false;
    const nombreCargo = cargo.nombre?.toLowerCase() || '';
    if (nombreCargo === 'administrador' || nombreCargo === 'auditor') return true;
    const rol = this.roles.find((r) => r.nombre?.toLowerCase() === nombreCargo);
    return !!(rol && Array.isArray(rol.menus) && rol.menus.length > 0);
  }

  onCargoChange() {
    if (this.cargoRequiereCredenciales()) {
      const dni = this.nuevoTrabajador.numeroDocumento || '';
      this.nuevoTrabajador.usuario = dni;
      if (!this.contrasenaEditadaManualmente || !this.nuevoTrabajador.contrasena?.trim()) {
        this.nuevoTrabajador.contrasena = dni;
      }
    } else {
      this.nuevoTrabajador.usuario = '';
      this.nuevoTrabajador.contrasena = '';
      this.contrasenaEditadaManualmente = false;
    }
  }

  obtenerNombreDocumento(): string {
    const doc = this.documentos.find((d) => d.id === this.nuevoTrabajador.id_documento);
    return doc ? doc.nombre : 'DNI';
  }

  obtenerNombreCargo(): string {
    const cargo = this.cargos.find((c) => c.id === this.nuevoTrabajador.id_cargo);
    return cargo ? cargo.nombre : '';
  }

  obtenerUsuarioLogueado(): string {
    try {
      const user = JSON.parse(localStorage.getItem('currentUser') || '{}');
      return user.username || '';
    } catch { return ''; }
  }

  // ── VALIDACIÓN GLOBAL ────────────────────────────────────────────────────────

  puedeGuardar(): boolean {
    const dniOk = this.dniValidado
      || (this.permiteEdicionManual
        && /^\d{8}$/.test(this.nuevoTrabajador.numeroDocumento || '')
        && !!this.nuevoTrabajador.nombre?.trim()
        && !!this.nuevoTrabajador.apellido_paterno?.trim());

    const credencialesOk = !this.cargoRequiereCredenciales()
      || (!!this.nuevoTrabajador.usuario?.trim() && !!this.nuevoTrabajador.contrasena?.trim());

    return !!(
      dniOk &&
      this.correoValidado &&
      !this.errorCelular &&
      this.direccionValida &&
      credencialesOk
    );
  }

  datosValidos(): boolean {
    const credencialesOk = !this.cargoRequiereCredenciales()
      || (!!this.nuevoTrabajador.usuario?.trim() && !!this.nuevoTrabajador.contrasena?.trim());

    if (this.permiteEdicionManual) {
      return !!(
        this.nuevoTrabajador.numeroDocumento?.trim() &&
        this.nuevoTrabajador.nombre?.trim() &&
        this.nuevoTrabajador.apellido_paterno?.trim() &&
        this.nuevoTrabajador.apellido_materno?.trim() &&
        this.nuevoTrabajador.correo?.trim() &&
        this.correoValidado &&
        this.direccionValida &&
        !this.errorCelular &&
        !this.errorCorreo &&
        credencialesOk
      );
    }

    return !!(
      this.dniValidado &&
      this.correoValidado &&
      !this.errorCelular &&
      this.nuevoTrabajador.nombre?.trim() &&
      this.direccionValida &&
      credencialesOk
    );
  }

  // ── GUARDAR ──────────────────────────────────────────────────────────────────

  guardarTrabajador() {
    this.dirTocado = true; // mostrar errores si empezó una dirección a medias

    if (!this.datosValidos()) {
      if (!this.direccionValida) {
        Swal.fire('Dirección incompleta', 'Si ingresas dirección, completa el nombre de vía y número/piso, o déjala vacía.', 'warning');
      } else if (this.errorCelular) {
        Swal.fire('Celular inválido', 'El celular debe iniciar con 9 y tener 9 dígitos, o quedar vacío.', 'warning');
      } else if (this.cargoRequiereCredenciales() && (!this.nuevoTrabajador.usuario?.trim() || !this.nuevoTrabajador.contrasena?.trim())) {
        Swal.fire('Credenciales requeridas', 'Completa el usuario y contraseña de acceso.', 'warning');
      } else {
        Swal.fire('Formulario incompleto', 'Valida el DNI y el correo electrónico antes de guardar.', 'warning');
      }
      return;
    }

    const payload: any = {
      numeroDocumento: this.nuevoTrabajador.numeroDocumento,
      nombre: this.nuevoTrabajador.nombre,
      apellido_paterno: this.nuevoTrabajador.apellido_paterno,
      apellido_materno: this.nuevoTrabajador.apellido_materno,
      celular: (this.nuevoTrabajador.celular || '').trim(),
      correo: this.nuevoTrabajador.correo,
      direccion: this.direccionCompleta,
      nombre_documento: this.obtenerNombreDocumento(),
      nombre_cargo: this.obtenerNombreCargo(),
      estado: this.nuevoTrabajador.estado,
      usuarioLogueado: this.obtenerUsuarioLogueado(),
    };

    if (this.cargoRequiereCredenciales()) {
      payload.usuario = this.nuevoTrabajador.usuario;
      payload.contrasena = this.nuevoTrabajador.contrasena;
    }

    this.http.post(`${this.URL_API}/crear`, payload, { responseType: 'text' }).subscribe({
      next: () => {
        Swal.fire('Guardado', 'Trabajador registrado', 'success').then(() => {
          this.router.navigate(['/sistema/trabajador']);
        });
      },
      error: (err) => {
        const msg = err.error || 'No se pudo registrar';
        if (msg.includes('error_dni_duplicado')) {
          Swal.fire('Error', 'El DNI ya está registrado', 'error');
        } else if (msg.includes('error_usuario_ya_existe')) {
          Swal.fire('Error', 'El nombre de usuario ya existe', 'error');
        } else if (msg.includes('error_usuario_logueado')) {
          Swal.fire('Error', 'Sesión no válida. Vuelva a iniciar sesión', 'error');
        } else {
          Swal.fire('Error', msg, 'error');
        }
      },
    });
  }

  desbloquearCampos() {
    this.permiteEdicionManual = true;
    this.dniValidado = false;
    Swal.fire({
      title: 'Campos desbloqueados',
      text: 'Ahora puede editar los datos manualmente.',
      icon: 'info',
      timer: 3000,
      showConfirmButton: false,
    });
  }

  cerrarModal() {
    this.router.navigate(['/sistema/trabajador']);
  }
}