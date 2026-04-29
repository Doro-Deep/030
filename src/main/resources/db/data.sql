-- ============================================================
-- 校园资源权限统一认证授权系统初始化数据脚本
-- ============================================================

USE campus_auth;

-- ------------------------------------------------------------
-- 1. 初始化部门数据
-- ------------------------------------------------------------
INSERT INTO sys_dept (id, dept_name, parent_id, ancestors, dept_code, sort, leader, phone, email, status) VALUES
(1, '总校', 0, '0', 'SCHOOL', 0, '张校长', '13800138000', 'principal@campus.edu', 1),
(2, '教务处', 1, '0,1', 'JWC', 1, '李主任', '13800138001', 'jwc@campus.edu', 1),
(3, '计算机学院', 1, '0,1', 'CS', 2, '王院长', '13800138002', 'cs@campus.edu', 1),
(4, '软件学院', 1, '0,1', 'SE', 3, '赵院长', '13800138003', 'se@campus.edu', 1),
(5, '计算机科学与技术系', 3, '0,1,3', 'CS_DEPT1', 1, '刘教授', '13800138004', 'cs_dept1@campus.edu', 1),
(6, '软件工程系', 4, '0,1,4', 'SE_DEPT1', 1, '陈教授', '13800138005', 'se_dept1@campus.edu', 1);

-- ------------------------------------------------------------
-- 2. 初始化角色数据
-- 角色级别: 数值越小级别越高
-- ------------------------------------------------------------
INSERT INTO sys_role (id, role_name, role_code, role_level, description, status, data_scope) VALUES
(1, '超级管理员', 'SUPER_ADMIN', 0, '系统最高权限管理员，拥有所有权限', 1, 1),
(2, '系统管理员', 'SYSTEM_ADMIN', 1, '系统管理员，可以管理用户、角色等', 1, 1),
(3, '教务管理员', 'EDU_ADMIN', 2, '教务管理员，负责教学相关管理', 1, 3),
(4, '学院管理员', 'COLLEGE_ADMIN', 3, '学院管理员，管理本院系数据', 1, 4),
(5, '教师', 'TEACHER', 4, '教师角色，拥有教学相关权限', 1, 5),
(6, '学生', 'STUDENT', 5, '学生角色，基础访问权限', 1, 5);

-- ------------------------------------------------------------
-- 3. 初始化菜单数据
-- ------------------------------------------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, menu_type, path, component, icon, sort, visible, status, permission_code) VALUES
-- 一级菜单
(1, '系统管理', 0, 1, '/system', 'Layout', 'system', 1, 1, 1, NULL),
(2, '用户管理', 0, 1, '/user', 'Layout', 'user', 2, 1, 1, NULL),
(3, '权限管理', 0, 1, '/permission', 'Layout', 'lock', 3, 1, 1, NULL),
(4, '日志管理', 0, 1, '/log', 'Layout', 'log', 4, 1, 1, NULL),
(5, '个人中心', 0, 1, '/profile', 'Layout', 'people', 5, 1, 1, NULL),

-- 系统管理子菜单
(11, '用户管理', 1, 2, '/system/user', 'system/user/index', 'user', 1, 1, 1, 'system:user:view'),
(12, '角色管理', 1, 2, '/system/role', 'system/role/index', 'peoples', 2, 1, 1, 'system:role:view'),
(13, '菜单管理', 1, 2, '/system/menu', 'system/menu/index', 'tree-table', 3, 1, 1, 'system:menu:view'),
(14, '部门管理', 1, 2, '/system/dept', 'system/dept/index', 'tree', 4, 1, 1, 'system:dept:view'),
(15, '令牌管理', 1, 2, '/system/token', 'system/token/index', 'token', 5, 1, 1, 'system:token:view'),

-- 用户管理子菜单
(21, '用户列表', 2, 2, '/user/list', 'user/list/index', 'list', 1, 1, 1, 'user:list:view'),
(22, '用户详情', 2, 2, '/user/detail', 'user/detail/index', 'detail', 2, 1, 1, 'user:detail:view'),

-- 权限管理子菜单
(31, '权限列表', 3, 2, '/permission/list', 'permission/list/index', 'list', 1, 1, 1, 'permission:list:view'),
(32, '角色权限分配', 3, 2, '/permission/role', 'permission/role/index', 'allocation', 2, 1, 1, 'permission:role:view'),
(33, '权限批量配置', 3, 2, '/permission/batch', 'permission/batch/index', 'batch', 3, 1, 1, 'permission:batch:view'),

-- 日志管理子菜单
(41, '操作日志', 4, 2, '/log/operation', 'log/operation/index', 'operation', 1, 1, 1, 'log:operation:view'),
(42, '登录日志', 4, 2, '/log/login', 'log/login/index', 'login', 2, 1, 1, 'log:login:view'),
(43, '异地登录记录', 4, 2, '/log/remote', 'log/remote/index', 'warning', 3, 1, 1, 'log:remote:view'),

-- 个人中心子菜单
(51, '个人信息', 5, 2, '/profile/info', 'profile/info/index', 'info', 1, 1, 1, 'profile:info:view'),
(52, '修改密码', 5, 2, '/profile/password', 'profile/password/index', 'password', 2, 1, 1, 'profile:password:view'),
(53, '登录记录', 5, 2, '/profile/login', 'profile/login/index', 'record', 3, 1, 1, 'profile:login:view'),

-- 按钮权限 - 用户管理
(111, '用户查询', 11, 3, NULL, NULL, NULL, 1, 1, 1, 'system:user:query'),
(112, '用户新增', 11, 3, NULL, NULL, NULL, 2, 1, 1, 'system:user:add'),
(113, '用户修改', 11, 3, NULL, NULL, NULL, 3, 1, 1, 'system:user:edit'),
(114, '用户删除', 11, 3, NULL, NULL, NULL, 4, 1, 1, 'system:user:delete'),
(115, '用户导出', 11, 3, NULL, NULL, NULL, 5, 1, 1, 'system:user:export'),
(116, '用户导入', 11, 3, NULL, NULL, NULL, 6, 1, 1, 'system:user:import'),
(117, '重置密码', 11, 3, NULL, NULL, NULL, 7, 1, 1, 'system:user:resetpwd'),

-- 按钮权限 - 角色管理
(121, '角色查询', 12, 3, NULL, NULL, NULL, 1, 1, 1, 'system:role:query'),
(122, '角色新增', 12, 3, NULL, NULL, NULL, 2, 1, 1, 'system:role:add'),
(123, '角色修改', 12, 3, NULL, NULL, NULL, 3, 1, 1, 'system:role:edit'),
(124, '角色删除', 12, 3, NULL, NULL, NULL, 4, 1, 1, 'system:role:delete'),
(125, '角色分配', 12, 3, NULL, NULL, NULL, 5, 1, 1, 'system:role:allocation');

-- ------------------------------------------------------------
-- 4. 初始化权限数据
-- ------------------------------------------------------------
INSERT INTO sys_permission (id, permission_name, permission_code, request_method, request_url, resource_type, menu_id, description, status, is_public) VALUES
-- 认证相关接口（公开）
(1, '用户登录', 'auth:login', 'POST', '/api/auth/login', 2, NULL, '用户登录接口', 1, 1),
(2, '用户登出', 'auth:logout', 'POST', '/api/auth/logout', 2, NULL, '用户登出接口', 1, 0),
(3, '刷新令牌', 'auth:refresh', 'POST', '/api/auth/refresh', 2, NULL, '刷新访问令牌', 1, 1),
(4, '获取验证码', 'auth:captcha', 'GET', '/api/auth/captcha', 2, NULL, '获取登录验证码', 1, 1),

-- 用户管理接口
(101, '用户列表查询', 'system:user:list', 'GET', '/api/system/user/list', 2, 11, '分页查询用户列表', 1, 0),
(102, '用户详情查询', 'system:user:get', 'GET', '/api/system/user/{id}', 2, 11, '根据ID查询用户详情', 1, 0),
(103, '新增用户', 'system:user:add', 'POST', '/api/system/user', 2, 112, '新增用户信息', 1, 0),
(104, '修改用户', 'system:user:edit', 'PUT', '/api/system/user', 2, 113, '修改用户信息', 1, 0),
(105, '删除用户', 'system:user:delete', 'DELETE', '/api/system/user/{id}', 2, 114, '根据ID删除用户', 1, 0),
(106, '批量删除用户', 'system:user:batchDelete', 'DELETE', '/api/system/user/batch', 2, 114, '批量删除用户', 1, 0),
(107, '重置用户密码', 'system:user:resetpwd', 'PUT', '/api/system/user/resetpwd/{id}', 2, 117, '重置用户密码', 1, 0),
(108, '修改用户状态', 'system:user:status', 'PUT', '/api/system/user/status', 2, 11, '修改用户启用/禁用状态', 1, 0),

-- 角色管理接口
(201, '角色列表查询', 'system:role:list', 'GET', '/api/system/role/list', 2, 12, '分页查询角色列表', 1, 0),
(202, '角色详情查询', 'system:role:get', 'GET', '/api/system/role/{id}', 2, 12, '根据ID查询角色详情', 1, 0),
(203, '新增角色', 'system:role:add', 'POST', '/api/system/role', 2, 122, '新增角色信息', 1, 0),
(204, '修改角色', 'system:role:edit', 'PUT', '/api/system/role', 2, 123, '修改角色信息', 1, 0),
(205, '删除角色', 'system:role:delete', 'DELETE', '/api/system/role/{id}', 2, 124, '根据ID删除角色', 1, 0),
(206, '分配角色菜单', 'system:role:menu', 'POST', '/api/system/role/menu', 2, 125, '为角色分配菜单权限', 1, 0),
(207, '分配角色权限', 'system:role:permission', 'POST', '/api/system/role/permission', 2, 125, '为角色分配接口权限', 1, 0),
(208, '分配用户角色', 'system:role:user', 'POST', '/api/system/role/user', 2, 125, '为用户分配角色', 1, 0),

-- 菜单管理接口
(301, '菜单列表查询', 'system:menu:list', 'GET', '/api/system/menu/list', 2, 13, '查询菜单列表（树形）', 1, 0),
(302, '菜单详情查询', 'system:menu:get', 'GET', '/api/system/menu/{id}', 2, 13, '根据ID查询菜单详情', 1, 0),
(303, '新增菜单', 'system:menu:add', 'POST', '/api/system/menu', 2, 13, '新增菜单信息', 1, 0),
(304, '修改菜单', 'system:menu:edit', 'PUT', '/api/system/menu', 2, 13, '修改菜单信息', 1, 0),
(305, '删除菜单', 'system:menu:delete', 'DELETE', '/api/system/menu/{id}', 2, 13, '根据ID删除菜单', 1, 0),
(306, '用户菜单树', 'system:menu:user', 'GET', '/api/system/menu/user', 2, 13, '获取当前用户的菜单树', 1, 0),

-- 权限管理接口
(401, '权限列表查询', 'permission:list', 'GET', '/api/permission/list', 2, 31, '分页查询权限列表', 1, 0),
(402, '权限详情查询', 'permission:get', 'GET', '/api/permission/{id}', 2, 31, '根据ID查询权限详情', 1, 0),
(403, '新增权限', 'permission:add', 'POST', '/api/permission', 2, 31, '新增权限信息', 1, 0),
(404, '修改权限', 'permission:edit', 'PUT', '/api/permission', 2, 31, '修改权限信息', 1, 0),
(405, '删除权限', 'permission:delete', 'DELETE', '/api/permission/{id}', 2, 31, '根据ID删除权限', 1, 0),
(406, '权限批量配置', 'permission:batch:config', 'POST', '/api/permission/batch/config', 2, 33, '批量配置角色权限', 1, 0),
(407, '权限批量导入', 'permission:batch:import', 'POST', '/api/permission/batch/import', 2, 33, '批量导入权限', 1, 0),
(408, '权限批量导出', 'permission:batch:export', 'GET', '/api/permission/batch/export', 2, 33, '批量导出权限', 1, 0),

-- 令牌管理接口
(501, '令牌列表查询', 'system:token:list', 'GET', '/api/system/token/list', 2, 15, '分页查询在线令牌', 1, 0),
(502, '强制下线', 'system:token:forceLogout', 'POST', '/api/system/token/forceLogout/{id}', 2, 15, '强制用户下线', 1, 0),
(503, '批量强制下线', 'system:token:batchForceLogout', 'POST', '/api/system/token/batchForceLogout', 2, 15, '批量强制用户下线', 1, 0),

-- 日志管理接口
(601, '操作日志列表', 'log:operation:list', 'GET', '/api/log/operation/list', 2, 41, '分页查询操作日志', 1, 0),
(602, '操作日志详情', 'log:operation:get', 'GET', '/api/log/operation/{id}', 2, 41, '根据ID查询操作日志详情', 1, 0),
(603, '清空操作日志', 'log:operation:clear', 'DELETE', '/api/log/operation/clear', 2, 41, '清空操作日志', 1, 0),
(604, '登录日志列表', 'log:login:list', 'GET', '/api/log/login/list', 2, 42, '分页查询登录日志', 1, 0),
(605, '异地登录记录', 'log:remote:list', 'GET', '/api/log/remote/list', 2, 43, '分页查询异地登录记录', 1, 0),
(606, '标记已读', 'log:remote:read', 'PUT', '/api/log/remote/read/{id}', 2, 43, '标记异地登录提醒已读', 1, 0),

-- 个人中心接口
(701, '获取个人信息', 'profile:info:get', 'GET', '/api/profile/info', 2, 51, '获取当前用户信息', 1, 0),
(702, '修改个人信息', 'profile:info:edit', 'PUT', '/api/profile/info', 2, 51, '修改当前用户信息', 1, 0),
(703, '修改密码', 'profile:password:edit', 'PUT', '/api/profile/password', 2, 52, '修改当前用户密码', 1, 0),
(704, '上传头像', 'profile:avatar:upload', 'POST', '/api/profile/avatar', 2, 51, '上传用户头像', 1, 0),
(705, '我的登录记录', 'profile:login:list', 'GET', '/api/profile/login/list', 2, 53, '获取当前用户登录记录', 1, 0);

-- ------------------------------------------------------------
-- 5. 初始化超级管理员用户
-- 密码: admin123 (BCrypt加密)
-- ------------------------------------------------------------
INSERT INTO sys_user (id, username, password, real_name, nickname, email, phone, gender, status) VALUES
(1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', '超级管理员', 'Admin', 'admin@campus.edu', '13800000000', 1, 1);

-- ------------------------------------------------------------
-- 6. 初始化测试用户
-- 密码: 123456 (BCrypt加密)
-- ------------------------------------------------------------
INSERT INTO sys_user (id, username, password, real_name, nickname, email, phone, gender, status) VALUES
(2, 'system_admin', '$2a$10$EqvwprLpEgh.1iGvjwQ1KOV6j48W5fN7mH3K4p6L5oN7mH3K4p6L', '系统管理员', '系统管理员', 'system@campus.edu', '13800000001', 1, 1),
(3, 'edu_admin', '$2a$10$EqvwprLpEgh.1iGvjwQ1KOV6j48W5fN7mH3K4p6L5oN7mH3K4p6L', '教务管理员', '教务管理员', 'edu@campus.edu', '13800000002', 1, 1),
(4, 'teacher01', '$2a$10$EqvwprLpEgh.1iGvjwQ1KOV6j48W5fN7mH3K4p6L5oN7mH3K4p6L', '张老师', '张老师', 'teacher01@campus.edu', '13800000010', 1, 1),
(5, 'student01', '$2a$10$EqvwprLpEgh.1iGvjwQ1KOV6j48W5fN7mH3K4p6L5oN7mH3K4p6L', '李明', '李明', 'student01@campus.edu', '13800000020', 1, 1);

-- ------------------------------------------------------------
-- 7. 初始化用户角色关联
-- ------------------------------------------------------------
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1),  -- admin -> 超级管理员
(2, 2),  -- system_admin -> 系统管理员
(3, 3),  -- edu_admin -> 教务管理员
(4, 5),  -- teacher01 -> 教师
(5, 6);  -- student01 -> 学生

-- ------------------------------------------------------------
-- 8. 初始化角色菜单关联（超级管理员拥有所有菜单）
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
-- 超级管理员所有菜单
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5),
(1, 11), (1, 12), (1, 13), (1, 14), (1, 15),
(1, 21), (1, 22),
(1, 31), (1, 32), (1, 33),
(1, 41), (1, 42), (1, 43),
(1, 51), (1, 52), (1, 53),
(1, 111), (1, 112), (1, 113), (1, 114), (1, 115), (1, 116), (1, 117),
(1, 121), (1, 122), (1, 123), (1, 124), (1, 125),

-- 系统管理员菜单
(2, 1), (2, 2), (2, 4), (2, 5),
(2, 11), (2, 12), (2, 15),
(2, 21), (2, 22),
(2, 41), (2, 42),
(2, 51), (2, 52), (2, 53),

-- 教务管理员菜单
(3, 2), (3, 5),
(3, 21), (3, 22),
(3, 51), (3, 52), (3, 53),

-- 教师菜单
(5, 5),
(5, 51), (5, 52), (5, 53),

-- 学生菜单
(6, 5),
(6, 51), (6, 52), (6, 53);

-- ------------------------------------------------------------
-- 9. 初始化角色权限关联（超级管理员拥有所有权限）
-- ------------------------------------------------------------
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
-- 超级管理员所有权限
(1, 1), (1, 2), (1, 3), (1, 4),
(1, 101), (1, 102), (1, 103), (1, 104), (1, 105), (1, 106), (1, 107), (1, 108),
(1, 201), (1, 202), (1, 203), (1, 204), (1, 205), (1, 206), (1, 207), (1, 208),
(1, 301), (1, 302), (1, 303), (1, 304), (1, 305), (1, 306),
(1, 401), (1, 402), (1, 403), (1, 404), (1, 405), (1, 406), (1, 407), (1, 408),
(1, 501), (1, 502), (1, 503),
(1, 601), (1, 602), (1, 603), (1, 604), (1, 605), (1, 606),
(1, 701), (1, 702), (1, 703), (1, 704), (1, 705);