import { Component, OnInit, OnDestroy, ChangeDetectorRef, inject, PLATFORM_ID, HostListener, ElementRef, ViewChild } from '@angular/core';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import Swal from 'sweetalert2';
import { PerfilService, PerfilTrabajador } from './perfil.service';

@Component({
  selector: 'app-perfil',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './perfil.html',
  styleUrl: './perfil.css',
})
export class Perfil implements OnInit, OnDestroy {
  private perfilService = inject(PerfilService);
  private cdr = inject(ChangeDetectorRef);
  private platformId = inject(PLATFORM_ID);
  private elRef = inject(ElementRef);

  @ViewChild('inputFotoPerfil') inputFotoPerfil!: ElementRef<HTMLInputElement>;

  cargando = true;
  guardando = false;
  subiendoFoto = false;
  errorCarga = '';

  perfil: PerfilTrabajador | null = null;
  celularEdit = '';
  celularOriginal = '';
  direccionOriginal = '';

  readonly tiposVia = ['Calle', 'Avenida', 'Urbanización', 'Edificio', 'Jirón', 'Pasaje', 'Prolongación'];
  dir = { tipo: 'Calle', nombre: '', numero: '' };
  dirTocado = false;
  celularTocado = false;

  mostrarMenuFoto = false;
  mostrarVisorFoto = false;

  private fotoSub?: Subscription;

  ngOnInit(): void {
    if (!isPlatformBrowser(this.platformId)) return;

    this.fotoSub = this.perfilService.fotoPerfil$.subscribe((foto) => {
      if (this.perfil) {
        this.perfil.fotoPerfil = foto;
        this.cdr.detectChanges();
      }
    });

    this.cargarPerfil();
  }

  ngOnDestroy(): void {
    this.fotoSub?.unsubscribe();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.mostrarMenuFoto) return;
    const avatarWrap = this.elRef.nativeElement.querySelector('.perfil-avatar-wrapper');
    if (avatarWrap && !avatarWrap.contains(event.target as Node)) {
      this.mostrarMenuFoto = false;
    }
  }

  cargarPerfil(): void {
    this.cargando = true;
    this.errorCarga = '';
    this.perfilService.obtenerMiPerfil().subscribe({
      next: (data) => {
        this.perfil = data;
        this.celularEdit = (data.celular || '').trim();
        this.celularOriginal = this.celularEdit;
        this.direccionOriginal = (data.direccion || '').trim();
        this.parsearDireccion(this.direccionOriginal);
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.cargando = false;
        this.errorCarga = err?.error?.mensaje || 'No se pudo cargar la información de tu perfil.';
        this.cdr.detectChanges();
      },
    });
  }

  parsearDireccion(raw: string): void {
    if (!raw || raw.trim() === '-' || raw.trim() === '') {
      this.dir = { tipo: 'Calle', nombre: '', numero: '' };
      return;
    }
    const tipo = this.tiposVia.find((t) => raw.toLowerCase().startsWith(t.toLowerCase()));
    if (tipo) {
      const sinTipo = raw.slice(tipo.length).trim();
      const match = sinTipo.match(/^(.*?)\s+(\S*\d\S*)$/);
      if (match) {
        this.dir = { tipo, nombre: match[1].trim(), numero: match[2].trim() };
      } else {
        this.dir = { tipo, nombre: sinTipo, numero: '' };
      }
    } else {
      this.dir = { tipo: 'Calle', nombre: raw, numero: '' };
    }
  }

  get nombreCompleto(): string {
    if (!this.perfil) return '';
    return [this.perfil.nombre, this.perfil.apellido_paterno, this.perfil.apellido_materno]
      .filter((p) => p && p.trim())
      .join(' ');
  }

  get inicialUsuario(): string {
    const n = this.perfil?.nombre || this.perfil?.username || 'U';
    return n.charAt(0).toUpperCase();
  }

  get direccionOmitida(): boolean {
    return !this.dir.nombre?.trim() && !this.dir.numero?.trim();
  }

  get direccionCompleta(): string {
    if (this.direccionOmitida) return '';
    const partes = [this.dir.tipo, this.dir.nombre, this.dir.numero].filter((p) => p?.trim());
    return partes.join(' ').trim();
  }

  get direccionValida(): boolean {
    if (this.direccionOmitida) return true;
    return !!(this.dir.tipo && this.dir.nombre?.trim() && this.dir.numero?.trim());
  }

  get celularValido(): boolean {
    const cel = (this.celularEdit || '').trim();
    return cel === '' || /^\d{9}$/.test(cel);
  }

  get hayCambios(): boolean {
    return (
      (this.celularEdit || '').trim() !== this.celularOriginal ||
      this.direccionCompleta !== this.direccionOriginal
    );
  }

  soloNumerosCelular(): void {
    this.celularEdit = (this.celularEdit || '').replace(/\D/g, '').slice(0, 9);
    this.celularTocado = true;
  }

  toggleMenuFoto(event: MouseEvent): void {
    event.stopPropagation();
    this.mostrarMenuFoto = !this.mostrarMenuFoto;
  }

  visualizarFoto(): void {
    this.mostrarMenuFoto = false;
    if (!this.perfil?.fotoPerfil) {
      Swal.fire({
        icon: 'info',
        title: 'Sin foto de perfil',
        text: 'Aún no has subido una foto de perfil. Usa "Reemplazar foto de perfil" para subir una.',
        confirmButtonColor: '#dc3545',
      });
      return;
    }
    this.mostrarVisorFoto = true;
  }

  cerrarVisorFoto(): void {
    this.mostrarVisorFoto = false;
  }

  abrirSelectorFoto(): void {
    this.mostrarMenuFoto = false;
    this.mostrarVisorFoto = false;
    this.inputFotoPerfil?.nativeElement?.click();
  }

  async onArchivoSeleccionado(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;

    this.subiendoFoto = true;
    this.cdr.detectChanges();

    try {
      const dataUrl = await this.perfilService.procesarImagenArchivo(file);
      this.perfilService.actualizarFotoPerfil(dataUrl).subscribe({
        next: (resp) => {
          this.subiendoFoto = false;
          if (resp?.ok) {
            if (this.perfil) {
              this.perfil.fotoPerfil = resp.fotoPerfil || dataUrl;
            }
            Swal.fire({
              icon: 'success',
              title: 'Foto actualizada',
              text: 'Tu foto de perfil fue guardada y registrada en auditoría.',
              timer: 2200,
              showConfirmButton: false,
            });
          } else {
            Swal.fire('Error', resp?.mensaje || 'No se pudo guardar la foto.', 'error');
          }
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.subiendoFoto = false;
          Swal.fire('Error', err?.error?.mensaje || 'No se pudo actualizar la foto de perfil.', 'error');
          this.cdr.detectChanges();
        },
      });
    } catch (e: any) {
      this.subiendoFoto = false;
      Swal.fire('Imagen no válida', e?.message || 'No se pudo procesar la imagen.', 'warning');
      this.cdr.detectChanges();
    }
  }

  quitarFotoPerfil(): void {
    this.mostrarMenuFoto = false;
    if (!this.perfil?.fotoPerfil) return;
    Swal.fire({
      title: '¿Quitar foto de perfil?',
      text: 'Se volverá a mostrar tu inicial en el sistema.',
      icon: 'question',
      showCancelButton: true,
      confirmButtonColor: '#dc3545',
      cancelButtonColor: '#6c757d',
      confirmButtonText: 'Sí, quitar',
      cancelButtonText: 'Cancelar',
    }).then((result) => {
      if (!result.isConfirmed) return;
      this.subiendoFoto = true;
      this.mostrarVisorFoto = false;
      this.perfilService.actualizarFotoPerfil(null).subscribe({
        next: (resp) => {
          this.subiendoFoto = false;
          if (this.perfil) {
            this.perfil.fotoPerfil = null;
          }
          if (resp?.ok) {
            Swal.fire({
              icon: 'success',
              title: 'Foto eliminada',
              timer: 1800,
              showConfirmButton: false,
            });
          }
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.subiendoFoto = false;
          Swal.fire('Error', err?.error?.mensaje || 'No se pudo eliminar la foto.', 'error');
          this.cdr.detectChanges();
        },
      });
    });
  }

  descartarCambios(): void {
    this.celularEdit = this.celularOriginal;
    this.parsearDireccion(this.direccionOriginal);
    this.dirTocado = false;
    this.celularTocado = false;
  }

  guardarCambios(): void {
    this.celularTocado = true;
    this.dirTocado = true;

    if (!this.hayCambios) {
      Swal.fire('Sin cambios', 'No has modificado tu celular ni tu dirección.', 'info');
      return;
    }

    if (!this.celularValido) {
      Swal.fire('Celular inválido', 'Ingresa un número de celular válido de 9 dígitos.', 'warning');
      return;
    }

    if (!this.direccionValida) {
      Swal.fire('Dirección incompleta', 'Completa el tipo de vía, nombre de vía y número/piso.', 'warning');
      return;
    }

    this.guardando = true;
    this.perfilService.actualizarMiPerfil(this.celularEdit.trim(), this.direccionCompleta).subscribe({
      next: (resp) => {
        this.guardando = false;
        if (resp?.ok) {
          this.celularOriginal = resp.celular ?? this.celularEdit.trim();
          this.direccionOriginal = resp.direccion ?? this.direccionCompleta;
          if (this.perfil) {
            this.perfil.celular = this.celularOriginal;
            this.perfil.direccion = this.direccionOriginal;
          }
          this.dirTocado = false;
          this.celularTocado = false;
          Swal.fire({
            icon: 'success',
            title: 'Perfil actualizado',
            text: 'Tus datos personales fueron actualizados y registrados en el módulo de Auditoría.',
            confirmButtonColor: '#dc3545',
          });
        } else {
          Swal.fire('Aviso', resp?.mensaje || 'No se realizaron cambios.', 'warning');
        }
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.guardando = false;
        Swal.fire('Error', err?.error?.mensaje || 'No se pudieron actualizar tus datos.', 'error');
        this.cdr.detectChanges();
      },
    });
  }
}
