package org.vndba.data.session.remote

import org.vndba.data.session.model.Account
import org.vndba.data.session.model.toPermissions

internal fun AuthInfoDto.toModel(): Account =
    Account(userId = id, username = username, permissions = permissions.toPermissions())
