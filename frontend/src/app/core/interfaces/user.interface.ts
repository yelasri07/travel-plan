export interface User {
    id: string,
    username: string,
    email: string,
    token?: string,
    role: string,
    authorities: Set<string>
}