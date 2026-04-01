create table api.user
(
    id            int auto_increment comment 'id'
        primary key,
    user_name     varchar(256)                           null comment '用户昵称',
    user_account  varchar(256)                           null comment '账号',
    user_password varchar(512)                           null comment '密码',
    user_avatar   varchar(1024)                          null comment '用户头像',
    user_gender   tinyint                                null comment '性别',
    user_role     varchar(256) default 'user'            not null comment '用户角色：user / admin',
    access_key    varchar(512)                           null comment 'accessKey',
    secret_key    varchar(512)                           null comment 'secretKey',
    create_time   datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time   datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_delete     tinyint      default 0                 not null comment '是否删除',
    constraint uni_account
        unique (user_account)
)
    comment '用户';

create table api.interface_info
(
    id              int auto_increment comment '主键'
        primary key,
    name            varchar(256)                       null comment '名称',
    description     varchar(256)                       null comment '描述',
    url             varchar(512)                       null comment '接口地址',
    request_params  text                               null comment '请求参数',
    request_header  text                               null comment '请求头',
    response_header text                               null comment '响应头',
    status          int      default 0                 not null comment '接口状态（0-关闭，1-开启）',
    method          varchar(256)                       null comment '请求类型',
    user_id         int                                null comment '创建人',
    create_time     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_delete       tinyint  default 0                 not null comment '是否删除(0-未删, 1-已删)'
)
    comment '接口信息';

create table api.user_interface_info
(
    id                int auto_increment comment '主键'
        primary key,
    user_id           int                                null comment '调用用户 id',
    interface_info_id int                                null comment '接口 id',
    total_num         int      default 0                 not null comment '总调用次数',
    left_num          int      default 0                 not null comment '剩余调用次数',
    status            int      default 0                 not null comment '0-正常，1-禁用',
    create_time       datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    update_time       datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    is_delete         tinyint  default 0                 not null comment '是否删除(0-未删, 1-已删)'
)
    comment '用户调用接口关系';

