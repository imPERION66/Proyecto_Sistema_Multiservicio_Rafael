import { API_BASE_URL } from '@config';
import { Component, OnInit, inject, ChangeDetectorRef, PLATFORM_ID } from '@angular/core';
import { CommonModule, isPlatformBrowser } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Router, RouterOutlet, NavigationEnd } from '@angular/router';
import Swal from 'sweetalert2';

@Component({
  selector: 'app-rol',
  imports: [CommonModule, FormsModule, RouterOutlet],
  templateUrl: './rol.html',
  styleUrl: './rol.css',
})
export class Rol implements OnInit {
  filtroBusqueda = '';
  filtroEstado: 'Todos' | 'Activos' | 'Inactivos' = 'Todos';
  roles: any[] = [];
  mostrarModal = false;

  private readonly rolesPrincipales = ['administrador', 'vendedor'];
  private URL = `${API_BASE_URL}/api/configuracion`;
  private platformId = inject(PLATFORM_ID);
  private cdr = inject(ChangeDetectorRef);

  constructor(
    private http: HttpClient,
    private router: Router,
  ) {
    this.router.events.subscribe((e) => {
      if (e instanceof NavigationEnd) {
        const esRutaModal = /\/rol\/(agregar-rol|editar-rol)/.test(e.urlAfterRedirects);

        this.mostrarModal = esRutaModal;

        if (!esRutaModal) {
          this.cargarRoles();

          document.body.classList.remove('modal-open');
          document.body.style.overflow = '';

          document.querySelectorAll('.modal-backdrop').forEach((x) => x.remove());

          this.cdr.detectChanges();
        }
      }
    });
  }

  ngOnInit() {
    if (isPlatformBrowser(this.platformId)) {
      this.cargarRoles();
    }
  }

  cargarRoles() {
    this.http.get<any[]>(`${this.URL}/roles/listar`).subscribe({
      next: (data) => {
        this.roles = (data || []).map((rol) => {
          const nombre = (rol.nombre || '').trim();
          const esPrincipal =
            rol.esPrincipal === true ||
            this.rolesPrincipales.includes(nombre.toLowerCase());
          const asociados = Number(rol.asociados || 0);

          let descripcion = 'Rol del sistema · Sin asociados';
          if (esPrincipal) {
            descripcion = asociados > 0
              ? `Rol principal · ${asociados} ${asociados === 1 ? 'asociado' : 'asociados'}`
              : 'Rol principal del sistema';
          } else if (asociados > 0) {
            descripcion = `Rol del sistema · ${asociados} ${asociados === 1 ? 'asociado' : 'asociados'}`;
          }

          return {
            id: rol.id,
            nombre,
            menus: rol.menus || [],
            descripcion,
            activo: rol.estado === 'Activo',
            asociados,
            esPrincipal,
          };
        });
        this.cdr.detectChanges();
      },
      error: (e) => console.error('Error al cargar roles:', e),
    });
  }

  get totalRoles(): number {
    return this.roles.length;
  }

  get totalActivos(): number {
    return this.roles.filter((r) => r.activo).length;
  }

  get totalInactivos(): number {
    return this.roles.filter((r) => !r.activo).length;
  }

  get rolesFiltrados() {
    const busqueda = this.filtroBusqueda.trim().toLowerCase();
    return this.roles.filter((r) => {
      if (this.filtroEstado === 'Activos' && !r.activo) return false;
      if (this.filtroEstado === 'Inactivos' && r.activo) return false;
      if (!busqueda) return true;
      const txt = `${r.nombre} ${(r.menus || []).join(' ')}`.toLowerCase();
      return txt.includes(busqueda);
    });
  }

  puedeEliminar(rol: any): boolean {
    return !rol.esPrincipal && (rol.asociados || 0) === 0;
  }

  motivoNoEliminable(rol: any): string {
    if (rol.esPrincipal) {
      return `El rol "${rol.nombre}" es un rol principal del sistema y está protegido.`;
    }
    if ((rol.asociados || 0) > 0) {
      return `Tiene ${rol.asociados} trabajador(es) o usuario(s) asociado(s). Desactívelo desde Editar.`;
    }
    return 'Eliminar rol';
  }

  abrirModal() {
    this.router.navigate(['/sistema', 'configuracion', 'rol', 'agregar-rol']);
  }

  abrirModalEdit(rol: any) {
    this.router.navigate(['/sistema', 'configuracion', 'rol', 'editar-rol', rol.id], {
      state: { datosRol: rol },
    });
  }

  eliminarRol(rol: any) {
    if (!this.puedeEliminar(rol)) {
      Swal.fire({
        title: 'Rol protegido',
        text: this.motivoNoEliminable(rol),
        icon: 'info',
        confirmButtonColor: '#b91c1c',
      });
      return;
    }

    Swal.fire({
      title: `¿Eliminar rol "${rol.nombre}"?`,
      text: 'Este rol no tiene trabajadores ni usuarios asociados. Se eliminará permanentemente de la base de datos.',
      icon: 'warning',
      showCancelButton: true,
      confirmButtonColor: '#b91c1c',
      cancelButtonColor: '#64748b',
      confirmButtonText: 'Sí, eliminar',
      cancelButtonText: 'Cancelar',
    }).then((result) => {
      if (!result.isConfirmed) return;

      this.http.delete<any>(`${this.URL}/roles/eliminar/${rol.id}`).subscribe({
        next: (res) => {
          Swal.fire({
            title: 'Eliminado',
            text: res?.mensaje || `El rol "${rol.nombre}" fue eliminado correctamente.`,
            icon: 'success',
            confirmButtonColor: '#b91c1c',
          });
          this.cargarRoles();
        },
        error: (err) => {
          const msg =
            err?.error?.mensaje ||
            'No se pudo eliminar el rol. Verifique si tiene usuarios o trabajadores asociados.';
          Swal.fire({
            title: 'No se pudo eliminar',
            text: msg,
            icon: 'warning',
            confirmButtonColor: '#b91c1c',
          });
          this.cargarRoles();
        },
      });
    });
  }

  exportarExcel() {
    const payload = this.rolesFiltrados.map((r) => ({
      id: r.id,
      nombre: r.nombre,
      descripcion: r.descripcion,
      menus: r.menus ? r.menus.join(', ') : '',
      estado: r.activo ? 'Activo' : 'Inactivo'
    }));

    if (!payload || payload.length === 0) {
      Swal.fire('Atención', 'No hay registros en la tabla para exportar', 'info');
      return;
    }
    this.http.post(`${this.URL}/roles/export/excel`, payload, { responseType: 'blob' }).subscribe({
      next: (blob: Blob) => {
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        const timestamp = new Date().getTime();
        link.download = `Reporte_Roles_${timestamp}.xlsx`;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        window.URL.revokeObjectURL(url);
        Swal.fire('¡Éxito!', 'El reporte de Excel corporativo se ha descargado', 'success');
      },
      error: (err) => {
        console.error('Error al exportar Excel:', err);
        Swal.fire('Error', 'El servidor no pudo procesar la descarga de Excel', 'error');
      },
    });
  }
}
