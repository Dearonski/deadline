package io.github.dearonski.deadline.share

val ShareError.message: String
    get() = when (this) {
        ShareError.NoServer -> "Адрес сервера обмена не задан. Укажите его в настройках."
        ShareError.InvalidCode -> "Код состоит из 6 латинских букв и цифр, например K7M2QX."
        ShareError.NotFound -> "Код не найден. Проверьте, правильно ли он введён."
        ShareError.Expired -> "Срок действия кода истёк. Попросите поделиться заданием ещё раз."
        ShareError.Network -> "Не удалось связаться с сервером. Проверьте интернет и адрес сервера в настройках."
        ShareError.LocalNetworkDenied ->
            "Сервер находится в локальной сети, а доступ к ней не разрешён. " +
                "Включите «Устройства поблизости» в настройках приложения."
        is ShareError.Server -> "Сервер ответил ошибкой. Попробуйте ещё раз позже."
    }
