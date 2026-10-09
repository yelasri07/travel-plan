const url = "http://localhost:8080"
export const APIS = {
    auth: {
        login: `${url}/api/auth/login`
    },
    user: {
        me: `${url}/api/users/me`,
        create: `${url}/api/users`
    }
}