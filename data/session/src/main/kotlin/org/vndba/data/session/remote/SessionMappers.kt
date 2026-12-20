package org.vndba.data.session.remote

import org.vndba.data.session.model.AuthInfo

internal fun AuthInfoDto.toModel(): AuthInfo = AuthInfo(id = id, username = username, permissions = permissions)
