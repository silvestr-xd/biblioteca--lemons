export interface ApiMessage { fecha: string; estado: 'correcto' | 'error'; mensaje: string }

export interface Rol { codr: number; nombre: string }
export interface Proceso { codp: number; nombre: string; enlace: string }
export interface Menu { codm: number; nombre: string; procesos: Proceso[] }
export interface SessionUser extends ApiMessage {
    cedula: number | null; user: string; username: string; token: string | null;
    token_type: string; expires_in: number; roles: Rol[]; rolActivo: number | null;
    menus: Menu[]; foto: boolean;
}
export interface ProcesoResponse extends ApiMessage { proceso: Proceso; implementado: boolean }
