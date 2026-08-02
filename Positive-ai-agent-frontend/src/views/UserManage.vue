<template>
  <div class="user-manage">
    <!-- 顶部导航 -->
    <div class="top-nav">
      <div class="nav-left">
        <span class="logo" @click="$router.push('/home')" style="cursor: pointer;">🤖 Positive AI Agent</span>
        <a-menu mode="horizontal" :selectedKeys="[activeMenu]" @click="onMenuClick">
          <a-menu-item key="user">用户管理</a-menu-item>
          <a-menu-item key="token">Token 详情</a-menu-item>
        </a-menu>
      </div>
      <div class="nav-right">
        <a-dropdown>
          <div class="user-info">
            <a-avatar :src="userInfo?.userAvatar" size="small">
              {{ userInfo?.userName?.charAt(0) || 'U' }}
            </a-avatar>
            <span>{{ userInfo?.userName || '用户' }}</span>
          </div>
          <template #overlay>
            <a-menu>
              <a-menu-item @click="showProfile = true">个人信息</a-menu-item>
              <a-menu-item @click="handleLogout">退出登录</a-menu-item>
            </a-menu>
          </template>
        </a-dropdown>
      </div>
    </div>

    <!-- 主内容：用户管理 -->
    <div class="main-content" v-show="activeMenu === 'user'">
      <!-- 搜索区域 -->
      <div class="search-area">
        <a-form layout="inline" :model="searchForm" @finish="handleSearch">
          <a-form-item label="账号">
            <a-input v-model:value="searchForm.userAccount" placeholder="输入账号" allowClear />
          </a-form-item>
          <a-form-item label="用户名">
            <a-input v-model:value="searchForm.userName" placeholder="输入用户名" allowClear />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" html-type="submit">搜索</a-button>
            <a-button style="margin-left: 8px" @click="handleReset">重置</a-button>
          </a-form-item>
        </a-form>
      </div>

      <!-- 用户列表 -->
      <a-table
          :columns="columns"
          :data-source="userList"
          :loading="loading"
          :pagination="pagination"
          :scroll="{ x: 1300, y: 600 }"
          @change="handleTableChange"
          rowKey="id"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'userAvatar'">
            <a-avatar :src="record.userAvatar" size="small">
              {{ record.userName?.charAt(0) || 'U' }}
            </a-avatar>
          </template>
          <template v-if="column.key === 'userRole'">
            <a-tag :color="record.userRole === 'admin' ? 'blue' : 'green'">
              {{ record.userRole === 'admin' ? '管理员' : '普通用户' }}
            </a-tag>
          </template>
          <template v-if="column.dataIndex === 'createTime'">
            {{ dayjs(record.createTime).format('YYYY-MM-DD HH:mm:ss') }}
          </template>
          <template v-if="column.dataIndex === 'updateTime'">
            {{ dayjs(record.updateTime).format('YYYY-MM-DD HH:mm:ss') }}
          </template>
          <template v-if="column.key === 'action'">
            <a-button type="link" size="small" @click="handleEdit(record)">编辑</a-button>
            <span style="display: inline-flex; align-items: center;">
              <a-button
                  type="link"
                  size="small"
                  danger
                  @click="handleDelete(record)"
                  :disabled="deleteLoading[record.id]"
              >
                删除
              </a-button>
              <a-spin
                  size="small"
                  v-if="deleteLoading[record.id]"
                  style="margin-left: 4px;"
              />
            </span>
          </template>
        </template>
      </a-table>
    </div>

    <!-- 主内容：Token 详情 -->
    <div class="main-content" v-show="activeMenu === 'token'">
      <div class="search-area">
        <a-form layout="inline" :model="tokenSearchForm" @finish="handleTokenSearch">
          <a-form-item label="用户名">
            <a-input v-model:value="tokenSearchForm.userName" placeholder="输入用户名" allowClear />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" html-type="submit">搜索</a-button>
            <a-button style="margin-left: 8px" @click="handleTokenReset">重置</a-button>
          </a-form-item>
        </a-form>
      </div>

      <a-table
          :columns="tokenColumns"
          :data-source="tokenList"
          :loading="tokenLoading"
          :pagination="tokenPagination"
          :scroll="{ x: 1200, y: 600 }"
          @change="handleTokenTableChange"
          rowKey="id"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'inputTokens'">
            <span class="token-num">{{ formatToken(record.inputTokens) }}</span>
          </template>
          <template v-if="column.key === 'outputTokens'">
            <span class="token-num">{{ formatToken(record.outputTokens) }}</span>
          </template>
          <template v-if="column.key === 'totalTokens'">
            <span class="token-total">{{ formatToken(record.totalTokens) }}</span>
          </template>
          <template v-if="column.key === 'callCount'">
            {{ record.callCount ?? 0 }}
          </template>
          <template v-if="column.key === 'createTime'">
            {{ record.createTime ? dayjs(record.createTime).format('YYYY-MM-DD HH:mm:ss') : '-' }}
          </template>
          <template v-if="column.key === 'updateTime'">
            {{ record.updateTime ? dayjs(record.updateTime).format('YYYY-MM-DD HH:mm:ss') : '-' }}
          </template>
        </template>
      </a-table>
    </div>

    <!-- 个人信息弹窗 -->
    <a-modal v-model:open="showProfile" title="个人信息" @ok="handleUpdateSelf" okText="保存" cancelText="取消">
      <a-form layout="vertical" v-if="userInfo">
        <a-form-item label="账号">
          <a-input :value="userInfo.userAccount" disabled />
        </a-form-item>
        <a-form-item label="用户名">
          <a-input v-model:value="selfEditForm.userName" placeholder="请输入用户名" />
        </a-form-item>
        <a-form-item label="头像链接">
          <a-input v-model:value="selfEditForm.userAvatar" placeholder="请输入头像URL" />
        </a-form-item>
        <a-divider>修改密码（选填）</a-divider>
        <a-form-item label="新密码">
          <a-input-password v-model:value="selfEditForm.newPassword" placeholder="不修改请留空" />
        </a-form-item>
        <a-form-item label="确认新密码">
          <a-input-password v-model:value="selfEditForm.confirmPassword" placeholder="请再次输入新密码" />
        </a-form-item>
      </a-form>
    </a-modal>

    <!-- 编辑用户弹窗 -->
    <a-modal v-model:open="showEdit" title="编辑用户" @ok="handleUpdateUser" okText="保存" cancelText="取消">
      <a-form layout="vertical">
        <a-form-item label="账号">
          <a-input :value="editForm.userAccount" disabled />
        </a-form-item>
        <a-form-item label="用户名">
          <a-input v-model:value="editForm.userName" placeholder="请输入用户名" />
        </a-form-item>
        <a-form-item label="头像链接">
          <a-input v-model:value="editForm.userAvatar" placeholder="请输入头像URL" />
        </a-form-item>
        <a-form-item label="角色">
          <a-select v-model:value="editForm.userRole">
            <a-select-option value="user">普通用户</a-select-option>
            <a-select-option value="admin">管理员</a-select-option>
          </a-select>
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import dayjs from 'dayjs'
import { getUserListPage, deleteUser, updateUser, userLogout, getCurrentUser, getTokenUsageListPage } from '@/api/user'
import activityMonitor from '@/utils/activityMonitor'

const router = useRouter()
const activeMenu = ref('user')
const loading = ref(false)
const userList = ref([])
const userInfo = ref(null)
const showProfile = ref(false)
const showEdit = ref(false)
const deleteLoading = reactive({})

const tokenLoading = ref(false)
const tokenList = ref([])
const tokenSearchForm = reactive({
  userName: ''
})
const tokenPagination = reactive({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  pageSizeOptions: ['10', '20', '50', '100'],
  showTotal: (total) => `共 ${total} 条`
})

const searchForm = reactive({
  userAccount: '',
  userName: ''
})

const selfEditForm = reactive({
  userName: '',
  userAvatar: '',
  newPassword: '',
  confirmPassword: ''
})

const editForm = reactive({
  id: '',
  userAccount: '',
  userName: '',
  userAvatar: '',
  userRole: ''
})

const pagination = reactive({
  current: 1,
  pageSize: 20,
  total: 0,
  showSizeChanger: true,
  pageSizeOptions: ['10', '20', '50', '100'],
  showTotal: (total) => `共 ${total} 条`
})

const columns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 200, ellipsis: true },
  { title: '账号', dataIndex: 'userAccount', key: 'userAccount', width: 120 },
  { title: '用户名', dataIndex: 'userName', key: 'userName', width: 100 },
  { title: '头像', dataIndex: 'userAvatar', key: 'userAvatar', width: 70 },
  { title: '简介', dataIndex: 'userProfile', key: 'userProfile', width: 100, ellipsis: true },
  { title: '用户角色', dataIndex: 'userRole', key: 'userRole', width: 100 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 170 },
  { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 170 },
  { title: '操作', key: 'action', width: 200, fixed: 'right' }
]

const tokenColumns = [
  { title: '用户ID', dataIndex: 'userId', key: 'userId', width: 200, ellipsis: true },
  { title: '用户名', dataIndex: 'userName', key: 'userName', width: 120 },
  { title: '输入 Tokens', dataIndex: 'inputTokens', key: 'inputTokens', width: 130 },
  { title: '输出 Tokens', dataIndex: 'outputTokens', key: 'outputTokens', width: 130 },
  { title: '总 Tokens', dataIndex: 'totalTokens', key: 'totalTokens', width: 130 },
  { title: '调用次数', dataIndex: 'callCount', key: 'callCount', width: 100 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 170 },
  { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 170 }
]

const formatToken = (n) => Number(n || 0).toLocaleString('zh-CN')

const onMenuClick = ({ key }) => {
  activeMenu.value = key
  if (key === 'token') {
    fetchTokenList()
  } else if (key === 'user') {
    fetchUserList()
  }
}

const fetchUserList = async () => {
  loading.value = true
  try {
    const res = await getUserListPage({
      current: pagination.current,
      pageSize: pagination.pageSize,
      ...searchForm
    })
    userList.value = res.data.records || []
    pagination.total = res.data.total || 0
  } catch (error) {
    message.error(error.message || '获取用户列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  fetchUserList()
}

const handleReset = () => {
  searchForm.userAccount = ''
  searchForm.userName = ''
  pagination.current = 1
  fetchUserList()
}

const handleTableChange = (pag) => {
  pagination.current = pag.current
  pagination.pageSize = pag.pageSize
  fetchUserList()
}

const fetchTokenList = async () => {
  tokenLoading.value = true
  try {
    const res = await getTokenUsageListPage({
      current: tokenPagination.current,
      pageSize: tokenPagination.pageSize,
      userName: tokenSearchForm.userName || undefined
    })
    tokenList.value = res.data?.records || []
    tokenPagination.total = res.data?.total || 0
  } catch (error) {
    message.error(error.message || '获取 Token 详情失败')
  } finally {
    tokenLoading.value = false
  }
}

const handleTokenSearch = () => {
  tokenPagination.current = 1
  fetchTokenList()
}

const handleTokenReset = () => {
  tokenSearchForm.userName = ''
  tokenPagination.current = 1
  fetchTokenList()
}

const handleTokenTableChange = (pag) => {
  tokenPagination.current = pag.current
  tokenPagination.pageSize = pag.pageSize
  fetchTokenList()
}

const handleDelete = (record) => {
  Modal.confirm({
    title: '确认删除',
    content: `确认删除用户 "${record.userAccount}" 吗？删除后不可恢复`,
    okText: '确认',
    cancelText: '取消',
    onOk: async () => {
      try {
        deleteLoading[record.id] = true
        await deleteUser(record.id)
        message.success('删除成功')
        fetchUserList()
      } catch (error) {
        message.error(error.message || '删除失败')
      } finally {
        deleteLoading[record.id] = false
      }
    }
  })
}

const handleLogout = async () => {
  try {
    await userLogout()
    localStorage.removeItem('userInfo')
    activityMonitor.stop()
    message.success('已成功退出登录')
    router.push('/login')
  } catch (error) {
    localStorage.removeItem('userInfo')
    activityMonitor.stop()
    message.success('已成功退出登录')
    router.push('/login')
  }
}

const handleEdit = (record) => {
  editForm.id = record.id
  editForm.userAccount = record.userAccount
  editForm.userName = record.userName || ''
  editForm.userAvatar = record.userAvatar || ''
  editForm.userRole = record.userRole || 'user'
  showEdit.value = true
}

const handleUpdateUser = async () => {
  try {
    await updateUser({
      id: editForm.id,
      userName: editForm.userName,
      userAvatar: editForm.userAvatar,
      userRole: editForm.userRole
    })
    message.success('更新成功')
    showEdit.value = false
    fetchUserList()
  } catch (error) {
    message.error(error.message || '更新失败')
  }
}

const handleUpdateSelf = async () => {
  if (selfEditForm.newPassword || selfEditForm.confirmPassword) {
    if (selfEditForm.newPassword !== selfEditForm.confirmPassword) {
      message.error('两次输入的密码不一致')
      return
    }
    if (selfEditForm.newPassword.length < 8) {
      message.error('密码至少8个字符')
      return
    }
  }

  try {
    const updateData = {
      id: userInfo.value.id,
      userName: selfEditForm.userName,
      userAvatar: selfEditForm.userAvatar
    }
    if (selfEditForm.newPassword) {
      updateData.userPassword = selfEditForm.newPassword
    }

    await updateUser(updateData)
    userInfo.value.userName = selfEditForm.userName
    userInfo.value.userAvatar = selfEditForm.userAvatar
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    message.success('个人信息更新成功')
    showProfile.value = false
  } catch (error) {
    message.error(error.message || '更新失败')
  }
}

watch(showProfile, (val) => {
  if (val && userInfo.value) {
    selfEditForm.userName = userInfo.value.userName || ''
    selfEditForm.userAvatar = userInfo.value.userAvatar || ''
    selfEditForm.newPassword = ''
    selfEditForm.confirmPassword = ''
  }
})

const checkAuth = async () => {
  try {
    const stored = localStorage.getItem('userInfo')
    if (stored) {
      userInfo.value = JSON.parse(stored)
      if (userInfo.value.userRole !== 'admin') {
        message.error('无权限访问')
        router.push('/home')
        return
      }
    } else {
      const res = await getCurrentUser()
      userInfo.value = res.data
      localStorage.setItem('userInfo', JSON.stringify(res.data))
      if (res.data.userRole !== 'admin') {
        message.error('无权限访问')
        router.push('/home')
      }
    }
  } catch (error) {
    router.push('/login')
  }
}

onMounted(() => {
  checkAuth()
  fetchUserList()
})
</script>

<style scoped>
/* 全局容器样式 */
.user-manage {
  height: 100vh;
  background: #f5f7fa;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 顶部导航 */
.top-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 24px;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  height: 60px;
  flex-shrink: 0;
}

.nav-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.logo {
  font-size: 18px;
  font-weight: 600;
  color: #7b68ee;
}

.nav-right .user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 12px;
  border-radius: 20px;
  transition: background 0.3s;
}

.nav-right .user-info:hover {
  background: #f5f5f5;
}

/* 主内容区域 - 核心滚动条样式（匹配截图） */
.main-content {
  flex: 1;
  padding: 24px;
  overflow-y: auto;
  /* 确保滚动条始终显示（可选，根据截图需求） */
  scrollbar-gutter: stable;
}

/* 1. 页面右侧主滚动条（精准匹配截图样式） */
.main-content::-webkit-scrollbar {
  width: 6px; /* 窄滚动条，和截图一致 */
  height: 6px;
}
/* 滚动条轨道：浅灰色，无圆角（截图里轨道几乎不可见） */
.main-content::-webkit-scrollbar-track {
  background: #f8f8f8;
  border-radius: 0;
}
/* 滚动条滑块：浅灰色，圆角，和截图一致 */
.main-content::-webkit-scrollbar-thumb {
  background: #d9d9d9; /* 截图里的浅灰色滑块 */
  border-radius: 3px; /* 小圆角，更贴近截图 */
  border: none; /* 去掉边框，还原截图效果 */
}
/* hover时滑块加深，和截图交互效果一致 */
.main-content::-webkit-scrollbar-thumb:hover {
  background: #bfbfbf;
}

/* 2. 表格内部滚动条（同步截图样式） */
:deep(.ant-table-body)::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}
:deep(.ant-table-body)::-webkit-scrollbar-track {
  background: #f8f8f8;
  border-radius: 0;
}
:deep(.ant-table-body)::-webkit-scrollbar-thumb {
  background: #d9d9d9;
  border-radius: 3px;
  border: none;
}
:deep(.ant-table-body)::-webkit-scrollbar-thumb:hover {
  background: #bfbfbf;
}

/* 3. 表格横向滚动条（可选，统一样式） */
:deep(.ant-table-header)::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}
:deep(.ant-table-header)::-webkit-scrollbar-track {
  background: #f8f8f8;
  border-radius: 0;
}
:deep(.ant-table-header)::-webkit-scrollbar-thumb {
  background: #d9d9d9;
  border-radius: 3px;
  border: none;
}

/* 搜索区域 */
.search-area {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 16px;
}

/* 表格容器样式 */
:deep(.ant-table) {
  background: #fff;
  border-radius: 8px;
}
:deep(.ant-table-wrapper) {
  background: #fff;
  border-radius: 8px;
}

/* 兼容Firefox浏览器的滚动条样式（可选） */
.main-content {
  scrollbar-width: thin; /* 窄滚动条 */
  scrollbar-color: #d9d9d9 #f8f8f8; /* 滑块颜色 轨道颜色 */
}
:deep(.ant-table-body) {
  scrollbar-width: thin;
  scrollbar-color: #d9d9d9 #f8f8f8;
}

.token-num {
  font-variant-numeric: tabular-nums;
  color: #1d2129;
}

.token-total {
  font-variant-numeric: tabular-nums;
  font-weight: 700;
  color: #165dff;
}

.conv-id {
  display: inline-block;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #86909c;
  font-size: 12px;
}
</style>