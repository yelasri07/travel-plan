// const url = "http://localhost:8080"
const url = ""
export const APIS = {
    auth: {
        login: `${url}/api/auth/login`
    },
    user: {
        me: `${url}/api/users/me`,
        users: `${url}/api/users`
    },
    travel: {
        travel: `${url}/api/travels`
    },
    media: {
        media: `${url}/api/media`
    },
    payment: {
        methods: `${url}/api/payments/methods`
    }
}
