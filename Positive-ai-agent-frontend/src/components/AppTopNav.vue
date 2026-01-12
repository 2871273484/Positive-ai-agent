<template>
  <div class="top-nav" :class="`theme-${theme}`">
    <div class="left-section">
      <button class="back-button" @click="goToHome" title="返回主页">
        <icon-left class="back-icon" />
      </button>
      <div class="app-title-box">
        <component :is="icon" class="app-icon" />
        <span class="app-name">{{ appName }}</span>
      </div>
    </div>
    
    <div class="user-info" v-if="userInfo">
      <a-dropdown>
        <div class="user-avatar-box">
          <a-avatar :src="userInfo.userAvatar" size="small">
            {{ userInfo.userName?.charAt(0) || 'U' }}
          </a-avatar>
          <span class="user-name">{{ userInfo.userName || '用户' }}</span>
        </div>
        <template #overlay>
          <a-menu>
            <a-menu-item @click="showProfile = true">
              <icon-user /> 个人信息
            </a-menu-item>
            <a-menu-item v-if="userInfo.userRole === 'admin'" @click="goToUserManage">
              <icon-user-group /> 用户管理
            </a-menu-item>
            <a-menu-divider />
            <a-menu-item @click="handleLogout">
              <icon-export /> 退出登录
            </a-menu-item>
          </a-menu>
        </template>
      </a-dropdown>
    </div>
    
    <!-- 个人信息弹窗 -->
    <a-modal v-model:open="showProfile" title="个人信息" @ok="handleUpdateProfile" okText="保存" cancelText="取消">
      <a-form layout="vertical" v-if="userInfo">
        <a-form-item label="账号">
          <a-input :value="userInfo.userAccount" disabled />
        </a-form-item>
        <a-form-item label="用户名">
          <a-input v-model:value="editForm.userName" placeholder="请输入用户名" />
        </a-form-item>
        <a-form-item label="头像链接">
          <a-input v-model:value="editForm.userAvatar" placeholder="请输入头像URL" />
        </a-form-item>
        <a-form-item label="角色">
          <a-tag :color="userInfo.userRole === 'admin' ? 'blue' : 'green'">
            {{ userInfo.userRole === 'admin' ? '管理员' : '普通用户' }}
          </a-tag>
        </a-form-item>
        <a-divider>修改密码（选填）</a-divider>
        <a-form-item label="新密码">
          <a-input-password v-model:value="editForm.newPassword" placeholder="不修改请留空" />
        </a-form-item>
        <a-form-item label="确认新密码">
          <a-input-password v-model:value="editForm.confirmPassword" placeholder="请再次输入新密码" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, watch } from 'vue';
import { useRouter } from 'vue-router';
import { IconUser, IconUserGroup, IconExport, IconLeft } from '@arco-design/web-vue/es/icon';
import { userLogout, updateUser } from '@/api/user';
import { Message } from '@arco-design/web-vue';
import activityMonitor from '@/utils/activityMonitor';

const props = defineProps({
  appName: {
    type: String,
    required: true
  },
  icon: {
    type: Object,
    required: true
  },
  theme: {
    type: String,
    default: 'love', // love, manus, exam, health
    validator: (value) => ['love', 'manus', 'exam', 'health'].includes(value)
  }
});

const router = useRouter();
const userInfo = ref(null);
const showProfile = ref(false);
const editForm = reactive({
  userName: '',
  userAvatar: '',
  newPassword: '',
  confirmPassword: ''
});

// 加载用户信息
const checkLogin = () => {
  const stored = localStorage.getItem('userInfo');
  if (stored) {
    userInfo.value = JSON.parse(stored);
  }
};

// 返回主页
const goToHome = () => {
  router.push('/home');
};

// 跳转到用户管理
const goToUserManage = () => {
  router.push('/user-manage');
};

// 更新个人信息
const handleUpdateProfile = async () => {
  if (editForm.newPassword || editForm.confirmPassword) {
    if (editForm.newPassword !== editForm.confirmPassword) {
      Message.error('两次输入的密码不一致');
      return;
    }
    if (editForm.newPassword.length < 8) {
      Message.error('密码至少8个字符');
      return;
    }
  }

  try {
    const updateData = {
      id: userInfo.value.id,
      userName: editForm.userName,
      userAvatar: editForm.userAvatar
    };
    if (editForm.newPassword) {
      updateData.userPassword = editForm.newPassword;
    }

    await updateUser(updateData);
    userInfo.value.userName = editForm.userName;
    userInfo.value.userAvatar = editForm.userAvatar;
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value));
    Message.success('个人信息更新成功');
    showProfile.value = false;
  } catch (error) {
    Message.error(error.message || '更新失败');
  }
};

// 退出登录
const handleLogout = async () => {
  try {
    await userLogout();
    localStorage.removeItem('userInfo');
    localStorage.removeItem('token');
    userInfo.value = null;
    activityMonitor.stop();
    Message.success('已成功退出登录');
    router.push('/login');
  } catch (error) {
    localStorage.removeItem('userInfo');
    localStorage.removeItem('token');
    userInfo.value = null;
    activityMonitor.stop();
    Message.success('已成功退出登录');
    router.push('/login');
  }
};

// 监听弹窗打开，初始化表单
watch(showProfile, (val) => {
  if (val && userInfo.value) {
    editForm.userName = userInfo.value.userName || '';
    editForm.userAvatar = userInfo.value.userAvatar || '';
    editForm.newPassword = '';
    editForm.confirmPassword = '';
  }
});

onMounted(() => {
  checkLogin();
});
</script>

<style scoped>
.top-nav {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 30px;
  background: rgba(255, 255, 255, 0.95);
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
  z-index: 100;
}

.left-section {
  display: flex;
  align-items: center;
  gap: 15px;
}

.back-button {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 2px solid;
  background: transparent;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
  position: relative;
  overflow: hidden;
}

.back-button::before {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 0;
  height: 0;
  border-radius: 50%;
  transform: translate(-50%, -50%);
  transition: all 0.4s ease;
}

.back-button:hover::before {
  width: 100%;
  height: 100%;
}

.back-button:hover {
  transform: translateX(-3px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.back-icon {
  font-size: 20px;
  position: relative;
  z-index: 1;
  transition: all 0.3s ease;
}

.back-button:hover .back-icon {
  transform: translateX(-2px);
}

.app-title-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 20px;
  border: 2px solid;
  border-radius: 25px;
  transition: all 0.3s;
}

.app-title-box:hover {
  transform: translateY(-2px);
}

.app-icon {
  font-size: 24px;
}

.app-name {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 1px;
}

.user-info {
  display: flex;
  align-items: center;
}

.user-avatar-box {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border-radius: 20px;
  cursor: pointer;
  transition: all 0.3s;
}

.user-name {
  font-size: 14px;
  font-weight: 500;
}

/* Love 主题 - 粉红色 */
.theme-love .back-button {
  border-color: rgba(255, 130, 150, 0.4);
  color: rgb(255, 130, 150);
}

.theme-love .back-button::before {
  background: rgba(255, 130, 150, 0.15);
}

.theme-love .back-button:hover {
  border-color: rgb(255, 130, 150);
  box-shadow: 0 4px 12px rgba(255, 130, 150, 0.3);
}

.theme-love .app-title-box {
  background: rgba(255, 130, 150, 0.1);
  border-color: rgba(255, 130, 150, 0.3);
}

.theme-love .app-title-box:hover {
  background: rgba(255, 130, 150, 0.15);
  border-color: rgba(255, 130, 150, 0.5);
}

.theme-love .app-icon,
.theme-love .app-name {
  color: rgb(255, 130, 150);
}

.theme-love .user-avatar-box {
  background: rgba(255, 130, 150, 0.1);
}

.theme-love .user-avatar-box:hover {
  background: rgba(255, 130, 150, 0.2);
}

.theme-love .user-name {
  color: rgb(255, 130, 150);
}

.theme-love {
  border-bottom-color: rgba(255, 130, 150, 0.2);
  box-shadow: 0 2px 10px rgba(255, 130, 150, 0.1);
}

/* Manus 主题 - 紫色 */
.theme-manus .back-button {
  border-color: rgba(150, 100, 255, 0.4);
  color: rgb(150, 100, 255);
}

.theme-manus .back-button::before {
  background: rgba(150, 100, 255, 0.15);
}

.theme-manus .back-button:hover {
  border-color: rgb(150, 100, 255);
  box-shadow: 0 4px 12px rgba(150, 100, 255, 0.3);
}

.theme-manus .app-title-box {
  background: rgba(150, 100, 255, 0.1);
  border-color: rgba(150, 100, 255, 0.3);
}

.theme-manus .app-title-box:hover {
  background: rgba(150, 100, 255, 0.15);
  border-color: rgba(150, 100, 255, 0.5);
}

.theme-manus .app-icon,
.theme-manus .app-name {
  color: rgb(150, 100, 255);
}

.theme-manus .user-avatar-box {
  background: rgba(150, 100, 255, 0.1);
}

.theme-manus .user-avatar-box:hover {
  background: rgba(150, 100, 255, 0.2);
}

.theme-manus .user-name {
  color: rgb(150, 100, 255);
}

.theme-manus {
  border-bottom-color: rgba(150, 100, 255, 0.2);
  box-shadow: 0 2px 10px rgba(150, 100, 255, 0.1);
}

/* Exam 主题 - 橙色 */
.theme-exam .back-button {
  border-color: rgba(255, 180, 50, 0.4);
  color: rgb(255, 180, 50);
}

.theme-exam .back-button::before {
  background: rgba(255, 180, 50, 0.15);
}

.theme-exam .back-button:hover {
  border-color: rgb(255, 180, 50);
  box-shadow: 0 4px 12px rgba(255, 180, 50, 0.3);
}

.theme-exam .app-title-box {
  background: rgba(255, 180, 50, 0.1);
  border-color: rgba(255, 180, 50, 0.3);
}

.theme-exam .app-title-box:hover {
  background: rgba(255, 180, 50, 0.15);
  border-color: rgba(255, 180, 50, 0.5);
}

.theme-exam .app-icon,
.theme-exam .app-name {
  color: rgb(255, 180, 50);
}

.theme-exam .user-avatar-box {
  background: rgba(255, 180, 50, 0.1);
}

.theme-exam .user-avatar-box:hover {
  background: rgba(255, 180, 50, 0.2);
}

.theme-exam .user-name {
  color: rgb(255, 180, 50);
}

.theme-exam {
  border-bottom-color: rgba(255, 180, 50, 0.2);
  box-shadow: 0 2px 10px rgba(255, 180, 50, 0.1);
}

/* Health 主题 - 青色 */
.theme-health .back-button {
  border-color: rgba(15, 198, 194, 0.4);
  color: rgb(15, 198, 194);
}

.theme-health .back-button::before {
  background: rgba(15, 198, 194, 0.15);
}

.theme-health .back-button:hover {
  border-color: rgb(15, 198, 194);
  box-shadow: 0 4px 12px rgba(15, 198, 194, 0.3);
}

.theme-health .app-title-box {
  background: rgba(15, 198, 194, 0.1);
  border-color: rgba(15, 198, 194, 0.3);
}

.theme-health .app-title-box:hover {
  background: rgba(15, 198, 194, 0.15);
  border-color: rgba(15, 198, 194, 0.5);
}

.theme-health .app-icon,
.theme-health .app-name {
  color: rgb(15, 198, 194);
}

.theme-health .user-avatar-box {
  background: rgba(15, 198, 194, 0.1);
}

.theme-health .user-avatar-box:hover {
  background: rgba(15, 198, 194, 0.2);
}

.theme-health .user-name {
  color: rgb(15, 198, 194);
}

.theme-health {
  border-bottom-color: rgba(15, 198, 194, 0.2);
  box-shadow: 0 2px 10px rgba(15, 198, 194, 0.1);
}
</style>
