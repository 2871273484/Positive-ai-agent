<template>
  <div class="add-user-container">
    <a-page-header
      title="添加用户"
      sub-title="创建新用户账号"
      @back="$router.back()"
    />
    
    <a-card class="form-card">
      <a-form
        ref="formRef"
        :model="userForm"
        :rules="rules"
        :label-col="{ span: 4 }"
        :wrapper-col="{ span: 16 }"
        @finish="handleSubmit"
      >
        <a-form-item label="用户账号" name="userAccount">
          <a-input v-model:value="userForm.userAccount" placeholder="请输入账号（至少4位）" />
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
          <a-alert message="默认密码为 12345678" type="info" show-icon style="margin-bottom: 16px" />
          <a-space>
            <a-button type="primary" html-type="submit" :loading="loading">提交</a-button>
            <a-button @click="$router.back()">取消</a-button>
          </a-space>
        </a-form-item>
      </a-form>
    </a-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { addUser } from '../../../api/user'
import { message } from 'ant-design-vue'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const userForm = reactive({
  userAccount: '',
  userName: '',
  userRole: 'user',
  userProfile: ''
})

const validateAccount = async (rule, value) => {
  if (!value) {
    return Promise.reject('请输入账号')
  }
  if (value.length < 4) {
    return Promise.reject('账号长度至少4位')
  }
  return Promise.resolve()
}

const rules = {
  userAccount: [{ validator: validateAccount, trigger: 'blur' }],
  userRole: [{ required: true, message: '请选择角色' }]
}

const handleSubmit = async () => {
  loading.value = true
  try {
    await addUser(userForm)
    message.success('添加成功')
    router.push('/admin/user/list')
  } catch (err) {
    // 错误已处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.add-user-container {
  padding: 24px;
}

.form-card {
  max-width: 800px;
}
</style>
