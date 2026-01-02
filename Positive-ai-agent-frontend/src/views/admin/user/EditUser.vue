<template>
  <div class="edit-user-container">
    <a-page-header
      title="编辑用户"
      sub-title="修改用户信息"
      @back="$router.back()"
    />
    
    <a-card class="form-card">
      <a-spin :spinning="pageLoading">
        <a-form
          ref="formRef"
          :model="userForm"
          :rules="rules"
          :label-col="{ span: 4 }"
          :wrapper-col="{ span: 16 }"
          @finish="handleSubmit"
        >
          <a-form-item label="用户ID">
            <a-input v-model:value="userForm.id" disabled />
          </a-form-item>
          
          <a-form-item label="用户账号">
            <a-input v-model:value="userForm.userAccount" disabled />
          </a-form-item>
          
          <a-form-item label="用户昵称" name="userName">
            <a-input v-model:value="userForm.userName" placeholder="请输入昵称" />
          </a-form-item>
          
          <a-form-item label="用户角色" name="userRole">
            <a-select v-model:value="userForm.userRole" placeholder="请选择角色">
              <a-select-option value="user">普通用户</a-select-option>
              <a-select-option value="admin">管理员</a-select-option>
            </a-select>
          </a-form-item>
          
          <a-form-item label="用户简介" name="userProfile">
            <a-textarea v-model:value="userForm.userProfile" :rows="3" placeholder="请输入简介" />
          </a-form-item>
          
          <a-form-item :wrapper-col="{ offset: 4, span: 16 }">
            <a-space>
              <a-button type="primary" html-type="submit" :loading="loading">保存</a-button>
              <a-button @click="$router.back()">取消</a-button>
            </a-space>
          </a-form-item>
        </a-form>
      </a-spin>
    </a-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getUserById, updateUser } from '../../../api/user'
import { message } from 'ant-design-vue'

const router = useRouter()
const route = useRoute()
const formRef = ref(null)
const loading = ref(false)
const pageLoading = ref(false)

const userForm = reactive({
  id: '',
  userAccount: '',
  userName: '',
  userRole: '',
  userProfile: ''
})

const rules = {
  userRole: [{ required: true, message: '请选择角色' }]
}

const fetchUser = async () => {
  const id = route.params.id
  if (!id) {
    router.back()
    return
  }
  
  pageLoading.value = true
  try {
    const res = await getUserById(id)
    const user = res.data
    userForm.id = user.id
    userForm.userAccount = user.userAccount
    userForm.userName = user.userName || ''
    userForm.userRole = user.userRole || 'user'
    userForm.userProfile = user.userProfile || ''
  } catch (err) {
    router.back()
  } finally {
    pageLoading.value = false
  }
}

const handleSubmit = async () => {
  loading.value = true
  try {
    await updateUser({
      id: userForm.id,
      userName: userForm.userName,
      userRole: userForm.userRole,
      userProfile: userForm.userProfile
    })
    message.success('更新成功')
    router.push('/admin/user/list')
  } catch (err) {
    // 错误已处理
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchUser()
})
</script>

<style scoped>
.edit-user-container {
  padding: 24px;
}

.form-card {
  max-width: 800px;
}
</style>
