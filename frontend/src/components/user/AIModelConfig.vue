<template>
  <div class="ai-model-config">
    <el-form
      ref="configFormRef"
      :model="configForm"
      :rules="configRules"
      label-width="120px"
      class="config-form"
    >
      <el-form-item label="启用自定义配置">
        <el-switch
          v-model="configForm.enabled"
          :active-value="1"
          :inactive-value="0"
          @change="handleEnabledChange"
        />
        <span class="form-tip">启用后将使用您的 API Key，禁用时使用平台默认配置</span>
      </el-form-item>

      <template v-if="configForm.enabled === 1">
        <el-divider content-position="left">
          <span style="font-size: 14px; color: #409eff;">📡 API 配置</span>
        </el-divider>

        <el-form-item label="提供商" prop="provider">
          <el-select
            v-model="configForm.provider"
            placeholder="选择 LLM 提供商"
            style="width: 100%"
            @change="handleProviderChange"
          >
            <el-option
              v-for="provider in providerOptions"
              :key="provider.value"
              :label="provider.label"
              :value="provider.value"
            >
              <div style="display: flex; justify-content: space-between; align-items: center;">
                <span>{{ provider.label }}</span>
                <el-tag size="small" type="info">{{ provider.defaultModel }}</el-tag>
              </div>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="API Key" prop="apiKey">
          <el-input
            v-model="configForm.apiKey"
            type="password"
            placeholder="请输入 API Key"
            show-password
            clearable
          />
          <div class="form-tip">
            您的 API Key 将被加密存储，仅用于调用 LLM 服务
          </div>
        </el-form-item>

        <el-form-item label="API 地址">
          <el-input
            v-model="configForm.baseUrl"
            placeholder="留空使用默认地址"
            clearable
          />
          <div class="form-tip">
            默认: {{ getCurrentProviderDefaultUrl() }}
          </div>
        </el-form-item>

        <el-divider content-position="left">
          <span style="font-size: 14px; color: #409eff;">⚙️ 模型参数</span>
        </el-divider>

        <el-form-item label="模型名称" prop="modelName">
          <el-input
            v-model="configForm.modelName"
            placeholder="请输入模型名称"
            clearable
          />
          <div class="form-tip">
            默认: {{ getCurrentProviderDefaultModel() }}
          </div>
        </el-form-item>

        <el-form-item label="温度">
          <el-slider
            v-model="configForm.temperature"
            :min="0"
            :max="2"
            :step="0.1"
            :marks="{ 0: '精确', 1: '平衡', 2: '创意' }"
            show-input
          />
        </el-form-item>

        <el-form-item label="最大 Token 数">
          <el-input-number
            v-model="configForm.maxTokens"
            :min="128"
            :max="32000"
            :step="256"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleTestConnection" :loading="testing">
            测试连接
          </el-button>
          <el-button type="success" @click="handleSave" :loading="saving">
            保存配置
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </template>

      <el-alert
        v-else
        title="使用平台默认配置"
        type="info"
        :closable="false"
        show-icon
      >
        <template #default>
          <p>当前使用平台提供的默认 LLM 配置</p>
          <p style="margin-top: 8px; font-size: 12px;">如需使用自己的 API Key，请开启"启用自定义配置"</p>
        </template>
      </el-alert>
    </el-form>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

// 定义 emit
const emit = defineEmits(['config-saved'])

const configFormRef = ref(null)
const testing = ref(false)
const saving = ref(false)
const providerOptions = ref([])

const configForm = reactive({
  provider: 'zhipu',
  apiKey: '',
  baseUrl: '',
  modelName: '',
  temperature: 0.7,
  maxTokens: 8192,
  enabled: 0
})

const configRules = {
  provider: [
    { required: true, message: '请选择提供商', trigger: 'change' }
  ],
  apiKey: [
    { required: true, message: '请输入 API Key', trigger: 'blur' }
  ],
  modelName: [
    { required: true, message: '请输入模型名称', trigger: 'blur' }
  ]
}

// 获取提供商选项
const fetchProviderOptions = async () => {
  try {
    const token = localStorage.getItem('token')
    const response = await axios.get('/api/ai/user/config/providers', {
      headers: { Authorization: token ? `Bearer ${token}` : '' }
    })
    if (response.data.code === 200) {
      providerOptions.value = response.data.data
    }
  } catch (error) {
    console.error('获取提供商选项失败:', error)
  }
}

// 获取当前配置
const fetchConfig = async () => {
  try {
    const token = localStorage.getItem('token')
    const response = await axios.get('/api/ai/user/config', {
      headers: { Authorization: token ? `Bearer ${token}` : '' }
    })
    if (response.data.code === 200 && response.data.data) {
      const data = response.data.data
      Object.assign(configForm, {
        provider: data.provider || 'zhipu',
        apiKey: '', // 不返回 API Key
        baseUrl: data.baseUrl || '',
        modelName: data.modelName || '',
        temperature: data.temperature || 0.7,
        maxTokens: data.maxTokens || 8192,
        enabled: data.enabled ?? 0
      })
    }
  } catch (error) {
    console.error('获取配置失败:', error)
  }
}

// 获取当前提供商的默认模型
const getCurrentProviderDefaultModel = () => {
  const provider = providerOptions.value.find(p => p.value === configForm.provider)
  return provider?.defaultModel || 'glm-4.5-air'
}

// 获取当前提供商的默认 URL
const getCurrentProviderDefaultUrl = () => {
  const provider = providerOptions.value.find(p => p.value === configForm.provider)
  return provider?.defaultBaseUrl || 'https://open.bigmodel.cn/api/paas/v4'
}

// 处理提供商变更
const handleProviderChange = () => {
  // 自动填充默认值
  if (!configForm.modelName) {
    configForm.modelName = getCurrentProviderDefaultModel()
  }
  if (!configForm.baseUrl) {
    configForm.baseUrl = ''
  }
}

// 处理启用状态变更
const handleEnabledChange = (val) => {
  if (val === 1 && !configForm.modelName) {
    configForm.modelName = getCurrentProviderDefaultModel()
  }
}

// 测试连接
const handleTestConnection = async () => {
  const valid = await configFormRef.value?.validate()
  if (!valid) return

  testing.value = true
  try {
    const token = localStorage.getItem('token')
    const response = await axios.post('/api/ai/user/config/test', {
      provider: configForm.provider,
      apiKey: configForm.apiKey,
      baseUrl: configForm.baseUrl,
      modelName: configForm.modelName
    }, {
      headers: { Authorization: token ? `Bearer ${token}` : '' }
    })

    if (response.data.code === 200) {
      if (response.data.data) {
        ElMessage.success('连接测试成功！')
      } else {
        ElMessage.error('连接测试失败，请检查配置')
      }
    } else {
      ElMessage.error(response.data.message || '连接测试失败')
    }
  } catch (error) {
    ElMessage.error('连接测试失败: ' + (error.response?.data?.message || error.message))
  } finally {
    testing.value = false
  }
}

// 保存配置
const handleSave = async () => {
  const valid = await configFormRef.value?.validate()
  if (!valid) return

  saving.value = true
  try {
    const token = localStorage.getItem('token')
    const response = await axios.post('/api/ai/user/config', configForm, {
      headers: { Authorization: token ? `Bearer ${token}` : '' }
    })

    if (response.data.code === 200) {
      ElMessage.success('配置保存成功！')
      // 触发配置保存事件
      emit('config-saved')
    } else {
      ElMessage.error(response.data.message || '保存失败')
    }
  } catch (error) {
    ElMessage.error('保存失败: ' + (error.response?.data?.message || error.message))
  } finally {
    saving.value = false
  }
}

// 重置
const handleReset = () => {
  configFormRef.value?.resetFields()
  fetchConfig()
}

onMounted(() => {
  fetchProviderOptions()
  fetchConfig()
})
</script>

<style scoped>
.ai-model-config {
  max-width: 600px;
}

.config-form {
  padding: 20px;
}

.form-tip {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
  line-height: 1.5;
}

:deep(.el-divider__text) {
  font-weight: 500;
}
</style>
