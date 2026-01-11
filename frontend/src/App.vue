<template>
  <div class="app-container">
    <el-container>
      <el-header class="header">
        <h1>文本转语音 (TTS) 测试平台</h1>
      </el-header>
      
      <el-main class="main-content">
        <el-card class="tts-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>TTS 生成</span>
            </div>
          </template>
          
          <el-form :model="form" label-width="100px" label-position="left">
            <el-form-item label="输入文本">
              <el-input
                v-model="form.text"
                type="textarea"
                :rows="6"
                placeholder="请输入要转换的文本（最多5000字符）"
                maxlength="5000"
                show-word-limit
                clearable
              />
            </el-form-item>
            
            <el-form-item label="语音类型">
              <el-select v-model="form.voice" placeholder="选择语音类型" style="width: 100%">
                <el-option label="默认" value="default" />
                <el-option label="女声" value="female" />
                <el-option label="男声" value="male" />
              </el-select>
            </el-form-item>
            
            <el-form-item>
              <el-button 
                type="primary" 
                :loading="loading"
                @click="generateSpeech"
                size="large"
                style="width: 100%"
              >
                {{ loading ? '生成中...' : '生成语音' }}
              </el-button>
            </el-form-item>
          </el-form>
          
          <el-divider />
          
          <div v-if="audioUrl" class="audio-section">
            <h3>生成的语音</h3>
            <audio :src="audioUrl" controls style="width: 100%"></audio>
            <div class="audio-actions">
              <el-button @click="downloadAudio" type="success" plain>
                下载音频
              </el-button>
              <el-button @click="clearAudio" type="info" plain>
                清除
              </el-button>
            </div>
          </div>
          
          <div v-if="errorMessage" class="error-message">
            <el-alert
              :title="errorMessage"
              type="error"
              :closable="true"
              @close="errorMessage = ''"
            />
          </div>
        </el-card>
        
        <el-card class="info-card" shadow="never">
          <template #header>
            <span>使用说明</span>
          </template>
          <ul class="info-list">
            <li>输入要转换的文本内容</li>
            <li>选择语音类型（可选）</li>
            <li>点击"生成语音"按钮</li>
            <li>等待生成完成后可以播放或下载音频文件</li>
          </ul>
        </el-card>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'

const form = ref({
  text: '',
  voice: 'default'
})

const loading = ref(false)
const audioUrl = ref('')
const errorMessage = ref('')
let audioBlob = null

const generateSpeech = async () => {
  if (!form.value.text.trim()) {
    ElMessage.warning('请输入要转换的文本')
    return
  }
  
  loading.value = true
  errorMessage.value = ''
  audioUrl.value = ''
  
  try {
    const response = await axios.post('/api/tts/generate', {
      text: form.value.text,
      voice: form.value.voice
    }, {
      responseType: 'blob'
    })
    
    audioBlob = response.data
    audioUrl.value = URL.createObjectURL(audioBlob)
    ElMessage.success('语音生成成功！')
    
  } catch (error) {
    console.error('生成失败:', error)
    errorMessage.value = error.response?.data?.message || '生成失败，请检查后端服务是否正常运行'
    ElMessage.error('生成失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

const downloadAudio = () => {
  if (!audioBlob) return
  
  const url = URL.createObjectURL(audioBlob)
  const link = document.createElement('a')
  link.href = url
  link.download = `tts_${Date.now()}.wav`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

const clearAudio = () => {
  if (audioUrl.value) {
    URL.revokeObjectURL(audioUrl.value)
  }
  audioUrl.value = ''
  audioBlob = null
}
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  height: 80px !important;
}

.header h1 {
  margin: 0;
  color: #303133;
  font-size: 28px;
  font-weight: 500;
}

.main-content {
  max-width: 900px;
  margin: 0 auto;
  padding: 40px 20px;
}

.tts-card {
  margin-bottom: 20px;
}

.card-header {
  font-size: 18px;
  font-weight: 500;
  color: #303133;
}

.audio-section {
  margin-top: 20px;
}

.audio-section h3 {
  margin-bottom: 15px;
  color: #303133;
  font-size: 16px;
}

.audio-actions {
  margin-top: 15px;
  display: flex;
  gap: 10px;
}

.error-message {
  margin-top: 20px;
}

.info-card {
  margin-top: 20px;
}

.info-list {
  margin: 0;
  padding-left: 20px;
  color: #606266;
  line-height: 2;
}

.info-list li {
  margin-bottom: 8px;
}
</style>
