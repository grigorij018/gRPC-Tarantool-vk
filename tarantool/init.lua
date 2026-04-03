box.cfg{
    listen = 3301
}

rawset(_G, 'kv_count', function()
    return box.space.KV:count()
end)

box.once('bootstrap-kv-service', function()
    local kv = box.schema.space.create('KV', {
        if_not_exists = true,
        engine = 'vinyl'
    })

    kv:format({
        {name = 'key', type = 'string'},
        {name = 'value', type = 'varbinary', is_nullable = true}
    })

    kv:create_index('primary', {
        if_not_exists = true,
        type = 'TREE',
        parts = {
            {field = 'key', type = 'string'}
        }
    })

    box.schema.user.create('app', {
        password = 'app-password',
        if_not_exists = true
    })

    box.schema.user.grant('app', 'read,write', 'space', 'KV', {if_not_exists = true})
    box.schema.user.grant('app', 'execute', 'universe', nil, {if_not_exists = true})
end)