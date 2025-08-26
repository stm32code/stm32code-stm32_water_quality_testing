#include "git.h"
#include "onenet.h"
#if OLED // OLED文件存在
#include "oled.h"
#endif
#include "dht11.h"
#include "adc.h"
#include "led.h"
#include "relay.h"  
#include "key.h"  
#include "sg90.h"
#include "delay.h"
#include "ds18b20.h"
//  C库
#include "cjson.h"
#include <string.h>
#include <stdio.h>

Data_TypeDef Data_init;						  // 设备数据结构体
Threshold_Value_TypeDef threshold_value_init; // 设备阈值设置结构体
Device_Satte_Typedef device_state_init;		  // 设备状态
Pwd_Box_Typedef box_pwd_init;				  // 设备密码

DHT11_Data_TypeDef DHT11_Data;
U8 key_num = 0;
U8 key_cope[4] = {0};
extern u8 ucDs18b20Id[8];
extern char TDS_Buff[6]; // TDS存放数

// 获取数据参数
mySta Read_Data(Data_TypeDef *Device_Data)
{
//	Read_DHT11(&DHT11_Data); //获取温湿度数据
	Device_Data->temperatuer = DS18B20_GetTemp_MatchRom(ucDs18b20Id); // 获取温度
	// Device_Data->muddy = 11.5;
	Device_Data->muddy = TDS_Value_Conversion(CHECK1);
	Device_Data->ph_value = Get_Adc_Average(CHECK2, 2) - 3;
	return MY_SUCCESSFUL;
}
// 初始化
mySta Reset_Threshole_Value(Pwd_Box_Typedef *box_pwd, Device_Satte_Typedef *device_state)
{
	// 密码初始
	box_pwd->Box1_Pwd = 1111;
	box_pwd->Box2_Pwd = 2222;
	box_pwd->Box3_Pwd = 3333;
	box_pwd->Door_Pwd = 1234;
	// 阈值定义

	// 状态重置
	device_state->open = 0;
	return MY_SUCCESSFUL;
}
// 更新OLED显示屏中内容
mySta Update_oled_massage()
{
#if OLED // 是否打开
	char str[50];
	// 更新OELD显示屏数据
	sprintf(str, "WATER");
	OLED_ShowString(42, 0, (unsigned char *)str, 16);
	sprintf(str, "temp: %.2f", Data_init.temperatuer);
	OLED_ShowString(10, 16, (unsigned char *)str, 16);
	sprintf(str, "muddy: %.1f", Data_init.muddy);
	OLED_ShowString(10, 32, (unsigned char *)str, 16);
	sprintf(str, "ph: %.1f", Data_init.ph_value);
	OLED_ShowString(10, 48, (unsigned char *)str, 16);
	OLED_Refresh(); // 开启显示
#endif

	return MY_SUCCESSFUL;
}

// 更新设备状态
mySta Update_device_massage()
{
	Automation_SG90_Angle(1, device_state_init.Turn/9+5);
	// 所有操作只执行一次，节约系统资源,
	if (Data_init.Flage==0) // 是否是APP控制
	{
		if (device_state_init.water_state && Data_init.muddy > 40)
		{
			// 关闭水泵
			device_state_init.water_state  = 0;
			RELAY4_ON;
		}
		else if (!device_state_init.water_state && Data_init.muddy < 40)
		{
			// 打开水泵
			device_state_init.water_state  = 1;
			RELAY4_OFF;
		}
	}else{

	}
	if (Data_init.App)
	{
		switch (Data_init.App)
		{
		case 1:
			OneNet_SendMqtt(2); // 发送数据到APP
			break;
		case 2:
			OneNet_SendMqtt(3); // 发送数据到APP
			break;
		default:
			break;
		}
		Data_init.App = 0;
	}
	return MY_SUCCESSFUL;
}

// 自动关闭舵机
void Automation_Close(void)
{

}

// 检测按键是否按下
static U8 num_on = 0;
static U8 key_old = 0;
void Check_Key_ON_OFF()
{
	U8 key;
	key = KEY_Scan(1);
	// 与上一次的键值比较 如果不相等，表明有键值的变化，开始计时
	if (key != 0 && num_on == 0)
	{
		key_old = key;
		num_on = 1;
	}
	if (key != 0 && num_on >= 1 && num_on <= Key_Scan_Time) // 25*10ms
	{
		num_on++; // 时间记录器
	}
	if (key == 0 && num_on > 0 && num_on < Key_Scan_Time) // 短按
	{
		switch (key_old)
		{
		case KEY1_PRES:
			printf("Key1_Short\n");
	
			break;
		case KEY2_PRES:
			printf("Key2_Short\n");
		

			break;
		case KEY3_PRES:
			printf("Key3_Short\n");
		
			break;

		default:
			break;
		}
		num_on = 0;
	}
	else if (key == 0 && num_on >= Key_Scan_Time) // 长按
	{
		switch (key_old)
		{
		case KEY1_PRES:
			printf("Key1_Long\n");
	

			break;
		case KEY2_PRES:
			printf("Key2_Long\n");
		
			break;
		case KEY3_PRES:
			printf("Key3_Long\n");

			break;
		default:
			break;
		}
		num_on = 0;
	}
}
// 解析json数据
mySta massage_parse_json(char *message)
{

	cJSON *cjson_test = NULL; // 检测json格式
	cJSON *cjson_data = NULL; // 数据
	const char *massage;
	// 定义数据类型
	u8 cjson_cmd; // 指令,方向

	/* 解析整段JSO数据 */
	cjson_test = cJSON_Parse(message);
	if (cjson_test == NULL)
	{
		// 解析失败
		printf("parse fail.\n");
		return MY_FAIL;
	}

	/* 依次根据名称提取JSON数据（键值对） */
	cjson_cmd = cJSON_GetObjectItem(cjson_test, "cmd")->valueint;
	/* 解析嵌套json数据 */
	cjson_data = cJSON_GetObjectItem(cjson_test, "data");

	switch (cjson_cmd)
	{
	case 0x01: // 消息包
	
		Data_init.Flage = cJSON_GetObjectItem(cjson_data, "Water")->valueint;
		//Data_init.Flage	device_state_init.open =	Data_init.Flage;
		Relay4_out=Data_init.Flage ;
	
		Data_init.App=1;
		break;
	case 0x02: // 消息包
		Data_init.App=2;
		device_state_init.Turn = cJSON_GetObjectItem(cjson_data, "Sg90")->valueint;

		break;
	case 0x03: // 数据包
		Data_init.App=3;

		break;
	case 0x04: // 数据包
		Data_init.App=4;
		break;
	default:
		break;
	}

	/* 清空JSON对象(整条链表)的所有数据 */
	cJSON_Delete(cjson_test);

	return MY_SUCCESSFUL;
}
