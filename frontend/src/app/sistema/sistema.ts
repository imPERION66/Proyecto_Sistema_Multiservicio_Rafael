import { Component, OnInit, OnDestroy, ChangeDetectorRef, inject, PLATFORM_ID, HostListener, ElementRef, ViewChild } from '@angular/core';
import { RouterOutlet, RouterLinkWithHref, RouterLinkActive, Router, NavigationEnd } from '@angular/router';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { Subscription } from 'rxjs';
import { filter } from 'rxjs/operators';
import Swal from 'sweetalert2';
import { PerfilService } from './perfil/perfil.service';

@Component({
  selector: 'app-sistema',
  imports: [CommonModule, RouterOutlet, RouterLinkWithHref, RouterLinkActive],
  templateUrl: './sistema.html',
  styleUrl: './sistema.css',
})
export class Sistema implements OnInit, OnDestroy {
  nombreRutaActual = 'Panel';
  menusAutorizados: string[] = [];
  usuarioActual: any = null;
  fotoPerfil: string | null = null;

  mostrarMenuFotoHeader = false;
  mostrarMenuPerfil = false;
  mostrarVisorFotoHeader = false;
  subiendoFotoHeader = false;

  @ViewChild('inputFotoHeader') inputFotoHeader!: ElementRef<HTMLInputElement>;

  private platformId = inject(PLATFORM_ID);
  private perfilService = inject(PerfilService);
  private elRef = inject(ElementRef);
  private fotoSub?: Subscription;
  private timerCerrarPerfil: any;

  private rutaNombres: { [key: string]: string } = {
    'dashboard':        'Dashboard',
    'perfil':           'Mi Perfil',
    'auditoria':        'Auditoría',
    'cliente':          'Clientes',
    'producto':         'Productos',
    'reabastecimiento': 'Reabastecimiento',
    'compra':           'Compras',
    'nueva-compra':     'Compras — Nueva Compra',
    'proveedor':        'Proveedores',
    'trabajador':       'Trabajadores',
    'configuracion':    'Configuración',
    'venta':            'Servicios — Venta',
    'mantenimiento':    'Servicios — Mantenimiento',
    'ventas':           'Servicios — Ventas',
    'crear':            'Servicios — Nueva Venta',
    'reporte-general':  'Servicios — Reporte General',
    'rol':              'Configuración — Roles',
    'agregar-rol':      'Configuración — Agregar Rol',
    'editar-rol':       'Configuración — Editar Rol',
    'actualizar-contrasena': 'Cambiar Contraseña',
  };

  constructor(private router: Router, private cdr: ChangeDetectorRef) {}

  ngOnInit() {
    this.cargarUsuario();
    this.actualizarNombre(this.router.url);

    if (isPlatformBrowser(this.platformId)) {
      this.perfilService.cargarFotoDesdeLocalStorage();
      this.fotoSub = this.perfilService.fotoPerfil$.subscribe((foto) => {
        this.fotoPerfil = foto;
        this.cdr.detectChanges();
      });

      // Sincronizar foto de perfil desde BD si ya había sesión activa
      if (this.usuarioActual?.username) {
        this.perfilService.obtenerMiPerfil().subscribe({
          error: () => { /* silencioso si aún no responde */ },
        });
      }
    }

    this.router.events
      .pipe(filter(event => event instanceof NavigationEnd))
      .subscribe((event: any) => {
        this.actualizarNombre(event.urlAfterRedirects || event.url);
        this.mostrarMenuPerfil = false;
        this.mostrarMenuFotoHeader = false;
        this.cdr.detectChanges();
      });
  }

  ngOnDestroy() {
    this.fotoSub?.unsubscribe();
    clearTimeout(this.timerCerrarPerfil);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent) {
    const area = this.elRef.nativeElement.querySelector('.top-navbar-profile-area');
    if (area && !area.contains(event.target as Node)) {
      this.mostrarMenuFotoHeader = false;
      this.mostrarMenuPerfil = false;
    }
  }

  cargarUsuario() {
    if (!isPlatformBrowser(this.platformId)) {
      return;
    }

    const userStr = localStorage.getItem('currentUser');
    if (userStr) {
      this.usuarioActual = JSON.parse(userStr);
      this.menusAutorizados = this.usuarioActual.menus || this.usuarioActual.accesoMenu || [];
      this.fotoPerfil = this.usuarioActual.fotoPerfil || null;
    }
  }

  toggleMenuFotoHeader(event: MouseEvent) {
    event.stopPropagation();
    this.mostrarMenuPerfil = false;
    this.mostrarMenuFotoHeader = !this.mostrarMenuFotoHeader;
  }

  toggleMenuPerfil(event: MouseEvent) {
    event.stopPropagation();
    this.mostrarMenuFotoHeader = false;
    this.mostrarMenuPerfil = !this.mostrarMenuPerfil;
  }

  abrirMenuPerfilHover() {
    clearTimeout(this.timerCerrarPerfil);
    if (!this.mostrarMenuFotoHeader) {
      this.mostrarMenuPerfil = true;
    }
  }

  programarCerrarMenuPerfil() {
    clearTimeout(this.timerCerrarPerfil);
    this.timerCerrarPerfil = setTimeout(() => {
      this.mostrarMenuPerfil = false;
      this.cdr.detectChanges();
    }, 180);
  }

  irAMiPerfil() {
    this.mostrarMenuPerfil = false;
    this.mostrarMenuFotoHeader = false;
    this.router.navigate(['/sistema/perfil']);
  }

  irACambiarContrasena() {
    this.mostrarMenuPerfil = false;
    this.mostrarMenuFotoHeader = false;
    this.router.navigate(['/sistema/configuracion/actualizar-contrasena']);
  }

  visualizarFotoHeader() {
    this.mostrarMenuFotoHeader = false;
    if (!this.fotoPerfil) {
      Swal.fire({
        icon: 'info',
        title: 'Sin foto de perfil',
        text: 'Aún no has subido una foto de perfil. Selecciona "Reemplazar foto de perfil" para subir una.',
        confirmButtonColor: '#dc3545',
      });
      return;
    }
    this.mostrarVisorFotoHeader = true;
  }

  cerrarVisorFotoHeader() {
    this.mostrarVisorFotoHeader = false;
  }

  abrirSelectorFotoHeader() {
    this.mostrarMenuFotoHeader = false;
    this.mostrarVisorFotoHeader = false;
    this.inputFotoHeader?.nativeElement?.click();
  }

  async onArchivoFotoHeader(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;

    this.subiendoFotoHeader = true;
    this.cdr.detectChanges();

    try {
      const dataUrl = await this.perfilService.procesarImagenArchivo(file);
      this.perfilService.actualizarFotoPerfil(dataUrl).subscribe({
        next: (resp) => {
          this.subiendoFotoHeader = false;
          if (resp?.ok) {
            Swal.fire({
              icon: 'success',
              title: 'Foto de perfil actualizada',
              timer: 2000,
              showConfirmButton: false,
            });
          } else {
            Swal.fire('Error', resp?.mensaje || 'No se pudo guardar la foto.', 'error');
          }
          this.cdr.detectChanges();
        },
        error: (err) => {
          this.subiendoFotoHeader = false;
          Swal.fire('Error', err?.error?.mensaje || 'No se pudo subir la foto de perfil.', 'error');
          this.cdr.detectChanges();
        },
      });
    } catch (e: any) {
      this.subiendoFotoHeader = false;
      Swal.fire('Imagen no válida', e?.message || 'No se pudo procesar la imagen.', 'warning');
      this.cdr.detectChanges();
    }
  }

  quitarFotoHeader() {
    this.mostrarMenuFotoHeader = false;
    if (!this.fotoPerfil) return;
    Swal.fire({
      title: '¿Quitar foto de perfil?',
      text: 'Se volverá a mostrar el ícono predeterminado.',
      icon: 'question',
      showCancelButton: true,
      confirmButtonColor: '#dc3545',
      cancelButtonColor: '#6c757d',
      confirmButtonText: 'Sí, quitar',
      cancelButtonText: 'Cancelar',
    }).then((result) => {
      if (!result.isConfirmed) return;
      this.subiendoFotoHeader = true;
      this.mostrarVisorFotoHeader = false;
      this.perfilService.actualizarFotoPerfil(null).subscribe({
        next: (resp) => {
          this.subiendoFotoHeader = false;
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
          this.subiendoFotoHeader = false;
          Swal.fire('Error', err?.error?.mensaje || 'No se pudo eliminar la foto.', 'error');
          this.cdr.detectChanges();
        },
      });
    });
  }

  tieneAcceso(menu: string): boolean {
    const normalizar = (s: string) =>
      (s || '')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toLowerCase()
        .trim();

    const buscado = normalizar(menu);

    if (this.menusAutorizados.some(m => normalizar(m) === buscado)) {
      return true;
    }

    if (buscado === 'venta' || buscado === 'mantenimiento') {
      return this.menusAutorizados.some(m => normalizar(m) === 'servicios');
    }

    return false;
  }

  private actualizarNombre(url: string) {
    const segmentos = url.split('/').filter(s => Boolean(s) && !s.includes('?'));
    const ultimo = segmentos[segmentos.length - 1];
    this.nombreRutaActual = this.rutaNombres[ultimo] ?? 'Panel';
  }

  getNombreRuta(): string {
    return this.nombreRutaActual;
  }

  getNombreUsuario(): string {
    if (!this.usuarioActual) return 'Usuario';
    const nombre = this.usuarioActual.nombre;
    const apellido = this.usuarioActual.apellido_paterno || '';
    if (nombre) {
      return `${nombre} ${apellido}`.trim();
    }
    return this.usuarioActual.rol || this.usuarioActual.username || 'Usuario';
  }

  getRolUsuario(): string {
    if (!this.usuarioActual) return 'Rol no definido';
    return this.usuarioActual.rol || 'Usuario';
  }

  getInicialUsuario(): string {
    if (!this.usuarioActual) return 'U';
    const nombre = this.usuarioActual.nombre;
    if (nombre && nombre.length > 0) {
      return nombre.charAt(0).toUpperCase();
    }
    const username = this.usuarioActual.username;
    if (username && username.length > 0) {
      return username.charAt(0).toUpperCase();
    }
    return 'U';
  }

  cerrarSesion() {
    this.mostrarMenuPerfil = false;
    this.mostrarMenuFotoHeader = false;
    if (isPlatformBrowser(this.platformId)) {
      localStorage.removeItem('currentUser');
      this.perfilService.sincronizarFotoLocal(null);
    }
    this.router.navigate(['/login']);
  }
}