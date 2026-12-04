import { Injectable, inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { API_BASE_URL } from '@config';

export interface PerfilTrabajador {
  idTrabajador: number;
  username: string;
  numeroDocumento: string;
  nombre: string;
  apellido_paterno: string;
  apellido_materno: string;
  celular: string;
  correo: string;
  direccion: string;
  cargo: string;
  rol: string;
  estado: string;
  fotoPerfil: string | null;
}

@Injectable({
  providedIn: 'root',
})
export class PerfilService {
  private http = inject(HttpClient);
  private platformId = inject(PLATFORM_ID);
  private URL_API = `${API_BASE_URL}/api/trabajadores`;

  private fotoPerfilSubject = new BehaviorSubject<string | null>(null);
  fotoPerfil$ = this.fotoPerfilSubject.asObservable();

  constructor() {
    this.cargarFotoDesdeLocalStorage();
  }

  cargarFotoDesdeLocalStorage(): void {
    if (!isPlatformBrowser(this.platformId)) return;
    try {
      const raw = localStorage.getItem('currentUser');
      if (raw) {
        const user = JSON.parse(raw);
        this.fotoPerfilSubject.next(user?.fotoPerfil || null);
      } else {
        this.fotoPerfilSubject.next(null);
      }
    } catch {
      this.fotoPerfilSubject.next(null);
    }
  }

  getFotoActual(): string | null {
    return this.fotoPerfilSubject.value;
  }

  sincronizarFotoLocal(fotoPerfil: string | null): void {
    const limpia = fotoPerfil && fotoPerfil.trim().length > 0 ? fotoPerfil.trim() : null;
    this.fotoPerfilSubject.next(limpia);
    if (!isPlatformBrowser(this.platformId)) return;
    try {
      const raw = localStorage.getItem('currentUser');
      if (raw) {
        const user = JSON.parse(raw);
        user.fotoPerfil = limpia;
        localStorage.setItem('currentUser', JSON.stringify(user));
      }
    } catch (e) {
      console.error('Error actualizando fotoPerfil en localStorage:', e);
    }
  }

  obtenerMiPerfil(): Observable<PerfilTrabajador> {
    return this.http.get<PerfilTrabajador>(`${this.URL_API}/mi-perfil`).pipe(
      tap((perfil) => {
        if (perfil) {
          this.sincronizarFotoLocal(perfil.fotoPerfil || null);
        }
      })
    );
  }

  actualizarMiPerfil(celular: string, direccion: string): Observable<any> {
    return this.http.put(`${this.URL_API}/mi-perfil`, { celular, direccion });
  }

  actualizarFotoPerfil(fotoPerfil: string | null): Observable<any> {
    return this.http.put<any>(`${this.URL_API}/mi-perfil/foto`, { fotoPerfil: fotoPerfil ?? '' }).pipe(
      tap((resp) => {
        if (resp?.ok) {
          this.sincronizarFotoLocal(resp.fotoPerfil || null);
        }
      })
    );
  }

  /**
   * Valida y comprime una imagen seleccionada por el usuario a un máximo de 480px
   * manteniendo la relación de aspecto para guardarla de forma ligera en BD.
   */
  procesarImagenArchivo(file: File): Promise<string> {
    return new Promise((resolve, reject) => {
      const tiposPermitidos = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp'];
      if (!tiposPermitidos.includes(file.type)) {
        reject(new Error('Solo se permiten imágenes en formato JPG, PNG o WEBP.'));
        return;
      }
      if (file.size > 5 * 1024 * 1024) {
        reject(new Error('La imagen no debe superar los 5 MB.'));
        return;
      }

      const reader = new FileReader();
      reader.onerror = () => reject(new Error('No se pudo leer el archivo seleccionado.'));
      reader.onload = () => {
        const img = new Image();
        img.onerror = () => reject(new Error('El archivo no es una imagen válida.'));
        img.onload = () => {
          const maxDim = 480;
          let width = img.width;
          let height = img.height;

          if (width > maxDim || height > maxDim) {
            if (width > height) {
              height = Math.round((height * maxDim) / width);
              width = maxDim;
            } else {
              width = Math.round((width * maxDim) / height);
              height = maxDim;
            }
          }

          const canvas = document.createElement('canvas');
          canvas.width = width;
          canvas.height = height;
          const ctx = canvas.getContext('2d');
          if (!ctx) {
            reject(new Error('No se pudo procesar la imagen en el navegador.'));
            return;
          }
          ctx.drawImage(img, 0, 0, width, height);

          let dataUrl = canvas.toDataURL('image/jpeg', 0.84);
          if (dataUrl.length > 450_000) {
            dataUrl = canvas.toDataURL('image/jpeg', 0.68);
          }
          resolve(dataUrl);
        };
        img.src = reader.result as string;
      };
      reader.readAsDataURL(file);
    });
  }
}
